package org.sourceanalysis.app.adapter.cli;

import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.RepositoryAnalysisAgent;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.code.publish.JavaCodeIndexReader;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryReference;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendToolIdentity;
import org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialAdapter;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseExecutionPreparation;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReader;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyBusinessViewImport;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementHistory;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementImport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedSupplement;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.analysis.persistence.publish.PersistenceMaterialReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceiptId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ArtifactStoreLimits;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.ArtifactQuery;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.OntologyUseExecutionContext;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;
import org.sourceanalysis.app.runtime.RepositoryAnalysisRunCoordinator;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.SelectedSourceBasisProjector;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/**
 * The one configured ontology entry route. It deliberately has no repository, scan, build, or
 * capture operation: all material is re-opened from the immutable publications named by v5.
 */
public final class OntologyConfiguredRuntime {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String CURRENT_CANONICAL_RECORD = "CURRENT_CANONICAL_RECORD_V1";
  private static final String RAW_RECORD_KEY_PREFIX = "raw-record-v1-";
  private static final String RAW_CANDIDATE_KEY_PREFIX = "raw-candidate-v1-";
  private static final OntologyRuntimeCodec ONTOLOGY_CODEC = new OntologyRuntimeCodec();
  private static final ArtifactStoreLimits STORE_LIMITS =
      new ArtifactStoreLimits(1_000, 384_000_000L, 1_000_000_000L, 1_100);
  private static final String CONFIG_SCHEMA = "repository-run-config-v5";
  private static final String LEGACY_ENTITY_CATALOG_READING_SCHEMA = "model-job-execution-config-v6";
  private static final String USE_TASK_READING_SCHEMA = "model-job-execution-config-v8";
  private static final String LEGACY_CATALOG_REFINEMENT_SCHEMA = "model-job-execution-config-v9";
  private static final String REVIEWED_SUPPLEMENT_REFINEMENT_SCHEMA = "model-job-execution-config-v10";
  private static final String PROTECTED_RECORD_CORRECTION_SCHEMA = "model-job-execution-config-v11";
  private static final String SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v12";
  private static final String REVIEWED_SCOPED_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v13";
  private static final String NATIVE_RELATION_REPLACEMENT_SCHEMA = "model-job-execution-config-v14";
  private static final String PROTECTED_SCOPED_CORRECTION_SCHEMA = "model-job-execution-config-v15";
  private static final String AFFECTED_SCOPED_TASK_READING_SCHEMA = "model-job-execution-config-v16";
  private static final String NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA = "model-job-execution-config-v17";
  private static final String PROTECTED_TARGET_CORRECTION_SCHEMA = "model-job-execution-config-v18";
  private static final String SEPARATED_HANDOFF_OR_VIEW_SCHEMA = "model-job-execution-config-v19";
  private static final String LEGACY_REVIEWED_VIEW_ADOPTION_SCHEMA = "model-job-execution-config-v20";
  private static final String SEMANTIC_CURRENT_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v21";
  private static final String RESOLVED_SEMANTIC_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v22";
  private static final String PROTECTED_CORRESPONDENCE_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v23";
  private static final String INDEPENDENT_SOURCE_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v24";
  private static final String SCOPED_SOURCE_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v25";
  private static final String COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v26";
  private static final String SCOPED_REFERENCE_BUSINESS_VIEW_SCHEMA = "model-job-execution-config-v27";
  private static final String COMPACT_BUSINESS_READINESS_SCHEMA = "model-job-execution-config-v28";
  private static final String CURRENT_RECORD_CORRECTION_SCHEMA = "model-job-execution-config-v29";
  private static final String SAVED_SCOPED_CORRECTIONS_SCHEMA = "model-job-execution-config-v34";
  private static final String SCOPED_LIVE_REVIEW_SCHEMA = "model-job-execution-config-v35";
  private static final String SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA = "model-job-execution-config-v36";
  private static final String ADOPTED_CITATION_HISTORY_MIGRATION_SCHEMA = "model-job-execution-config-v39";
  private static final String EVIDENCE_HISTORY_PLAN = "ontology-refinement-plan-v25";
  private static final String EVIDENCE_HISTORY_MODE = "MIGRATE_SCOPED_EVIDENCE_HISTORY";
  private static final String SCOPED_LIVE_CITATION_REPLACEMENT_SCHEMA = "model-job-execution-config-v37";
  private static final String SAVED_SCOPED_RELATIONS_SCHEMA = "model-job-execution-config-v33";
  private static final String REVIEWED_COMPOSITIONS_SCHEMA = "model-job-execution-config-v32";
  private static final String PROJECTED_SCOPED_USE_READING_SCHEMA = "model-job-execution-config-v30";
  private static final String SOURCE_BOUND_FIRST_LAYER_VALIDATION_SCHEMA = "model-job-execution-config-v38";
  private static final String FROZEN_PREFIX = "model-job-execution-config:";
  private static final Set<String> ROOT_FIELDS =
      Set.of("schemaVersion", "paths", "policies", "source", "ontology", "modelJobs");
  private static final Set<String> PATH_FIELDS =
      Set.of("runStore", "preparedSourceArchive", "journalDirectory");
  private static final Set<String> POLICY_FIELDS =
      Set.of("evidence", "technical", "sourcePreparation", "output");
  private static final Set<String> SOURCE_FIELDS = Set.of("preparedPublication");
  private static final Set<String> ONTOLOGY_FIELDS =
      Set.of(
          "evidenceInput",
          "navigationPublication",
          "persistencePublication",
          "profile",
          "manifestFingerprint",
          "selectedSingleTaskRefs",
          "selectedPairTaskRefs");
  private static final Set<String> MODEL_JOB_FIELDS = Set.of("maxConcurrentJobs", "provider");
  private static final Set<String> LEGACY_ENTITY_CATALOG_READING_FIELDS =
      Set.of(
          "schemaVersion",
          "normalizedConfig",
          "profile",
          "sourceBasis",
          "upstreamRefs",
          "selectedScope",
          "manifest",
          "outputControls",
          "modelSettings");
  private static final Set<String> USE_TASK_READING_FIELDS =
      Set.of(
          "schemaVersion",
          "normalizedConfig",
          "profile",
          "sourceBasis",
          "upstreamRefs",
          "selectedScope",
          "manifest",
          "outputControls",
          "modelSettings",
          "useExecution");
  private static final Set<String> SCOPED_USE_OR_BUSINESS_VIEW_FIELDS =
      Set.of(
          "schemaVersion",
          "normalizedConfig",
          "profile",
          "sourceBasis",
          "upstreamRefs",
          "selectedScope",
          "manifest",
          "outputControls",
          "modelSettings",
          "useExecution",
          "refinementExecution",
          "orchestration");
  private static final Set<String> LEGACY_CATALOG_REFINEMENT_FIELDS =
      Set.of(
          "schemaVersion",
          "normalizedConfig",
          "profile",
          "sourceBasis",
          "upstreamRefs",
          "selectedScope",
          "manifest",
          "outputControls",
          "modelSettings",
          "refinementExecution");
  private static final Set<String> REVIEWED_SUPPLEMENT_REFINEMENT_FIELDS = LEGACY_CATALOG_REFINEMENT_FIELDS;
  private static final Set<String> PROTECTED_RECORD_CORRECTION_FIELDS = REVIEWED_SUPPLEMENT_REFINEMENT_FIELDS;
  private static final Set<String> USE_TASK_MODEL_SETTINGS_FIELDS =
      Set.of("maxConcurrentJobs", "provider", "launcherRealPath");
  private static final Set<String> USE_TASK_EXECUTION_FIELDS =
      Set.of(
          "useManifest",
          "useManifestSha256",
          "materialFingerprint",
          "expandedTaskRefs",
          "expandedSelectionSha256",
          "frontendTool",
          "frontendLocators",
          "resourceDigests",
          "executionBinding");
  private static final Set<String> LEGACY_REFINEMENT_EXECUTION_FIELDS =
      Set.of(
          "plan",
          "planSha256",
          "inputSha256",
          "baseOutputPolicy",
          "resourceDigests",
          "executionBinding");
  private static final Set<String> REVIEWED_SUPPLEMENT_EXECUTION_FIELDS =
      Set.of(
          "plan",
          "planSha256",
          "inputSha256",
          "baseOutputPolicy",
          "resourceDigests",
          "executionBinding",
          "reviewedSupplement");
  private static final Set<String> LEGACY_REFINEMENT_RESOURCE_DIGEST_FIELDS =
      Set.of(
          "modelConfigurationSha256",
          "sourceMaterialSha256",
          "promptBundleSha256",
          "schemaBundleSha256",
          "privateImportSha256",
          "historicalReplaySha256");
  private static final Set<String> REVIEWED_SUPPLEMENT_RESOURCE_DIGEST_FIELDS =
      Set.of(
          "modelConfigurationSha256",
          "sourceMaterialSha256",
          "promptBundleSha256",
          "schemaBundleSha256",
          "privateImportSha256",
          "historicalReplaySha256",
          "reviewedSupplementSha256");
  private static final Set<String> V11_RESOURCE_DIGEST_FIELDS =
      Set.of(
          "modelConfigurationSha256",
          "sourceMaterialSha256",
          "promptBundleSha256",
          "schemaBundleSha256",
          "privateImportSha256",
          "historicalReplaySha256",
          "reviewedSupplementSha256",
          "recordCorrectionPolicySha256");
  private static final Set<String> REFINEMENT_PLAN_V1_FIELDS =
      Set.of(
          "schemaVersion",
          "planId",
          "baseCatalogCheckpoint",
          "scope",
          "budget",
          "privateImport",
          "historicalReplay",
          "tasks");
  private static final Set<String> REFINEMENT_PLAN_V2_FIELDS =
      Set.of(
          "schemaVersion",
          "planId",
          "baseCatalogCheckpoint",
          "scope",
          "budget",
          "privateImport",
          "historicalReplay",
          "reviewedSupplement",
          "tasks");
  private static final Set<String> REFINEMENT_PLAN_V3_FIELDS =
      Set.of(
          "schemaVersion",
          "planId",
          "baseCatalogCheckpoint",
          "scope",
          "budget",
          "privateImport",
          "historicalReplay",
          "reviewedSupplement",
          "recordCorrectionPolicy",
          "tasks");
  private static final Set<String> REFINEMENT_PLAN_V5_FIELDS =
      Set.of(
          "schemaVersion",
          "planId",
          "baseCatalogCheckpoint",
          "scope",
          "budget",
          "privateImport",
          "historicalReplay",
          "reviewedSupplement",
          "recordCorrectionPolicy",
          "businessViewRecipe",
          "tasks");
  private static final Set<String> REFINEMENT_SCOPE_FIELDS = Set.of("fingerprint", "taskRefs");
  private static final Set<String> REFINEMENT_BUDGET_FIELDS = Set.of("maxStarts", "maxConcurrency");
  private static final Set<String> REVIEWED_SAVED_READING_FIELDS =
      Set.of("taskKey", "priorRunId", "inputFingerprint", "outcomeSha256", "rawSha256");
  private static final Set<String> BASE_OUTPUT_POLICY_FIELDS =
      Set.of("snapshotFile", "sha256", "artifactPolicyRegistryRef");
  private static final String LEGACY_REFINEMENT_PLAN_SCHEMA = "ontology-refinement-plan-v1";
  private static final String REVIEWED_SUPPLEMENT_REFINEMENT_PLAN_SCHEMA = "ontology-refinement-plan-v2";
  private static final String PROTECTED_RECORD_CORRECTION_PLAN_SCHEMA = "ontology-refinement-plan-v3";
  private static final String SCOPED_BUSINESS_VIEW_PLAN_SCHEMA = "ontology-refinement-plan-v4";
  private static final String REVIEWED_SCOPED_BUSINESS_VIEW_PLAN_SCHEMA = "ontology-refinement-plan-v5";
  private static final String NATIVE_RELATION_REPLACEMENT_PLAN_SCHEMA = "ontology-refinement-plan-v6";
  private static final String PROTECTED_SCOPED_CORRECTION_PLAN_SCHEMA = "ontology-refinement-plan-v7";
  private static final String CANONICAL_RELATION_ADOPTION_PLAN_SCHEMA = "ontology-refinement-plan-v8";
  private static final String PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA = "ontology-refinement-plan-v9";
  private static final String BASE_OUTPUT_POLICY_DIRECTORY = "ontology-base-output-policies";
  private static final List<String> USE_PROMPT_RESOURCES =
      List.of(
          "common.zh.txt",
          "local.zh.txt",
          "reference.zh.txt",
          "computation.zh.txt",
          "business-binding.zh.txt",
          "output-contract.zh.txt");
  private static final String PROVIDER_KEY = "ontology-codex";

  private OntologyConfiguredRuntime() {}

  /** Internal provenance carrier; only this runtime can construct one after authentication. */
  public static final class VerifiedSealProvenance {
    private final ObjectNode metadata;

    private VerifiedSealProvenance(ObjectNode metadata) {
      this.metadata = java.util.Objects.requireNonNull(metadata, "seal provenance").deepCopy();
    }

    public ObjectNode metadata() {
      return metadata.deepCopy();
    }
  }

  /** Reads one saved review; the returned metadata is not a complete provenance token. */
  private static ObjectNode verifySavedSemanticReview(
      Path journal, AnalysisRunId runId, String taskKey, String expectedOutcomeSha256,
      String expectedCohortId) {
    if (journal == null || runId == null || taskKey == null
        || !taskKey.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}")) throw invalid();
    requireHash(expectedOutcomeSha256);
    requireHash(expectedCohortId);
    Path root;
    try {
      if (!journal.isAbsolute() || Files.isSymbolicLink(journal)
          || !Files.isDirectory(journal, LinkOption.NOFOLLOW_LINKS)) throw invalid();
      root = journal.toRealPath();
    } catch (IOException | SecurityException failure) {
      throw invalid();
    }
    Path directory = root;
    for (String part : List.of("model-jobs", runId.value().substring("analysis-run:".length()),
        "ontology-refinement", taskKey)) {
      directory = directory.resolve(part);
      if (Files.isSymbolicLink(directory) || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
        throw invalid();
      }
    }
    var store = new PrivateModelJobResultStore(root, runId, "ontology-refinement");
    ObjectNode started = store.readOntologyStarted(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    ObjectNode outcome = store.readOntologyOutcome(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    var capture = store.readOntologyRaw(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    byte[] startedBytes = savedReviewBytes(directory, "ontology-started.json");
    byte[] outcomeBytes = savedReviewBytes(directory, "ontology-outcome.json");
    byte[] rawBytes = savedReviewBytes(directory, "ontology-raw.json");
    if (!CANONICAL.encodeCanonical(started).equals(ImmutableBytes.copyOf(startedBytes))
        || !CANONICAL.encodeCanonical(outcome).equals(ImmutableBytes.copyOf(outcomeBytes))
        || !expectedOutcomeSha256.equals(sha256(outcomeBytes))) throw invalid();
    JsonNode rawNode = CANONICAL.parseCanonical(ImmutableBytes.copyOf(rawBytes));
    if (!(rawNode instanceof ObjectNode raw)) throw invalid();
    requireFields(raw, Set.of("schemaVersion", "status", "actualBytes", "retentionLimitBytes", "capturedUtf8Base64"));
    if (!"ontology-raw-capture-v1".equals(text(raw, "schemaVersion"))
        || capture.status() != org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE
        || capture.capturedUtf8() == null || !"COMPLETE".equals(text(raw, "status"))
        || !raw.path("actualBytes").isIntegralNumber()
        || raw.path("actualBytes").longValue() != capture.actualBytes()
        || !raw.path("retentionLimitBytes").isIntegralNumber()
        || raw.path("retentionLimitBytes").longValue() != capture.retentionLimitBytes()) throw invalid();
    try {
      if (!Arrays.equals(Base64.getDecoder().decode(text(raw, "capturedUtf8Base64")),
          capture.capturedUtf8().copyToByteArray())) throw invalid();
    } catch (IllegalArgumentException malformed) {
      throw invalid();
    }
    text(started, "schemaVersion");
    text(outcome, "schemaVersion");
    if (!"COMPLETED".equals(text(outcome, "status"))
        || !runId.value().equals(text(started, "runId"))
        || !runId.value().equals(text(outcome, "runId"))
        || !taskKey.equals(text(started, "target"))
        || !taskKey.equals(text(outcome, "target"))
        || !outcome.path("requestStarted").isBoolean() || !outcome.path("requestStarted").booleanValue()
        || !outcome.path("requestEnded").isBoolean() || !outcome.path("requestEnded").booleanValue()) throw invalid();
    for (String field : List.of("inputFingerprint", "physicalRequestKey", "cohortId",
        "inputSha256", "promptSha256", "schemaSha256", "sourcePacketSha256",
        "projectionReceiptSha256")) {
      String value = text(outcome, field);
      requireHash(value);
      if (!value.equals(text(started, field))) throw invalid();
    }
    for (String field : List.of("domain", "model", "reasoning", "serviceTier", "createdAt")) {
      if (!text(outcome, field).equals(text(started, field))) throw invalid();
    }
    if (!started.path("maxOutputBytes").isIntegralNumber()
        || !started.path("maxOutputBytes").canConvertToLong()
        || started.path("maxOutputBytes").longValue() <= 0
        || !outcome.path("maxOutputBytes").isIntegralNumber()
        || !outcome.path("maxOutputBytes").canConvertToLong()
        || outcome.path("maxOutputBytes").longValue() != started.path("maxOutputBytes").longValue()) throw invalid();
    if (!expectedCohortId.equals(text(outcome, "cohortId"))) throw invalid();
    ObjectNode author = object(outcome, "runtimeIdentity");
    requireFields(author, Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox"));
    for (String field : List.of("upstreamProvider", "model", "reasoningEffort", "sandbox")) text(author, field);
    if (!text(author, "model").equals(text(started, "model"))
        || !text(author, "reasoningEffort").equals(text(started, "reasoning"))) throw invalid();
    ObjectNode response = object(outcome, "parsedResponse");
    JsonNode captured = CANONICAL.parseStrictJson(capture.capturedUtf8());
    if (!CANONICAL.encodeCanonical(response).equals(CANONICAL.encodeCanonical(captured))) throw invalid();
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("runId", runId.value()).put("phase", "ontology-refinement").put("taskKey", taskKey);
    result.putObject("startedRef").put("recordKind", "ONTOLOGY_STARTED").put("sha256", sha256(startedBytes));
    result.putObject("outcomeRef").put("recordKind", "ONTOLOGY_OUTCOME").put("sha256", sha256(outcomeBytes));
    result.putObject("rawRef").put("recordKind", "ONTOLOGY_RAW").put("sha256", sha256(rawBytes));
    result.put("rawUtf8Sha256", sha256(capture.capturedUtf8().copyToByteArray()));
    for (String field : List.of("inputFingerprint", "physicalRequestKey", "cohortId")) result.put(field, text(outcome, field));
    result.set("author", author.deepCopy());
    result.set("parsedResponse", response.deepCopy());
    result.put("proposalState", "PROPOSAL_NOT_APPLIED");
    return result;
  }

  private static byte[] savedReviewBytes(Path directory, String fileName) {
    if (!Set.of("ontology-started.json", "ontology-outcome.json", "ontology-raw.json").contains(fileName)) throw invalid();
    Path file = directory.resolve(fileName);
    try {
      if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw invalid();
      try (var stream = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
        byte[] bytes = stream.readNBytes(32 * 1_048_576 + 1);
        if (bytes.length > 32 * 1_048_576) throw invalid();
        return bytes;
      }
    } catch (IOException | SecurityException failure) {
      throw invalid();
    }
  }

  /** Verifies registered file bytes only; this does not authenticate business semantics. */
  private static ObjectNode verifyArchiveConservation(
      Path declarationFile, String expectedSha256, ObjectNode sourceInventory) {
    if (declarationFile == null || sourceInventory == null) throw invalid();
    requireHash(expectedSha256);
    byte[] declarationBytes = boundedPrivateJson(declarationFile);
    if (!expectedSha256.equals(sha256(declarationBytes))) throw invalid();
    JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(declarationBytes));
    if (!(parsed instanceof ObjectNode declaration)) throw invalid();
    requireFields(declaration, Set.of("schemaVersion", "claim", "roots", "sourceInventory",
        "entries", "baselineInventories"));
    if (!"ontology-semantic-archive-declaration-v1".equals(text(declaration, "schemaVersion"))
        || !"ARCHIVE_BYTE_CONSERVATION_ONLY".equals(text(declaration, "claim"))) throw invalid();
    if (!sameCanonical(object(declaration, "sourceInventory"), sourceInventory)) throw invalid();
    Map<String, ObjectNode> baseline = readArchiveBaseline(array(declaration, "baselineInventories"));
    Map<String, Path> roots = new LinkedHashMap<>();
    Set<Path> distinctRoots = new LinkedHashSet<>();
    ArrayNode resultRoots = JsonNodeFactory.instance.arrayNode();
    for (JsonNode node : array(declaration, "roots")) {
      if (!(node instanceof ObjectNode root)) throw invalid();
      requireFields(root, Set.of("rootId", "absolutePath"));
      String rootId = text(root, "rootId");
      if (!rootId.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}")) throw invalid();
      Path path;
      try {
        String rawPath = text(root, "absolutePath");
        path = Path.of(rawPath);
        if (!path.isAbsolute() || !path.equals(path.normalize()) || !rawPath.equals(path.toString())
            || Files.isSymbolicLink(path) || !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) throw invalid();
        path = path.toRealPath();
      } catch (IOException | SecurityException failure) {
        throw invalid();
      }
      if (!distinctRoots.add(path) || roots.putIfAbsent(rootId, path) != null) throw invalid();
      resultRoots.addObject().put("rootId", rootId);
    }
    if (roots.isEmpty()) throw invalid();
    Set<String> members = new LinkedHashSet<>();
    Set<Path> physicalMembers = new LinkedHashSet<>();
    ArrayNode resultEntries = JsonNodeFactory.instance.arrayNode();
    for (JsonNode node : array(declaration, "entries")) {
      if (!(node instanceof ObjectNode entry)) throw invalid();
      requireFields(entry, Set.of("rootId", "relativePath", "bytes", "sha256", "kinds", "declaredBy"));
      String rootId = text(entry, "rootId");
      String relative = text(entry, "relativePath");
      Path root = roots.get(rootId);
      if (root == null || relative.startsWith("/") || relative.matches("^[a-zA-Z]:.*")
          || relative.contains("\\") || relative.indexOf('\0') >= 0
          || Arrays.stream(relative.split("/", -1)).anyMatch(part -> part.isEmpty() || part.equals(".") || part.equals(".."))
          || !members.add(rootId + "\0" + relative)) throw invalid();
      Path current = root;
      String[] parts = relative.split("/");
      for (int index = 0; index < parts.length; index++) {
        current = current.resolve(parts[index]);
        if (Files.isSymbolicLink(current)
            || (index < parts.length - 1 && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS))) throw invalid();
      }
      if (!current.startsWith(root) || !physicalMembers.add(current)
          || !entry.path("bytes").isIntegralNumber() || !entry.path("bytes").canConvertToLong()
          || entry.path("bytes").longValue() < 0) throw invalid();
      String expectedMemberSha = text(entry, "sha256");
      requireHash(expectedMemberSha);
      if (baseline != null) {
        ObjectNode expected = baseline.remove(rootId + "\0" + relative);
        if (expected == null || expected.path("bytes").longValue() != entry.path("bytes").longValue()
            || !expectedMemberSha.equals(text(expected, "sha256"))) throw invalid();
      }
      for (String field : List.of("kinds", "declaredBy")) {
        ArrayNode values = array(entry, field);
        if (values.isEmpty()) throw invalid();
        for (JsonNode value : values) if (!value.isTextual() || value.textValue().isBlank()) throw invalid();
      }
      verifyArchiveMember(current, entry.path("bytes").longValue(), expectedMemberSha);
      resultEntries.add(entry.deepCopy());
    }
    if (members.isEmpty() || (baseline != null && !baseline.isEmpty())) throw invalid();
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", "ontology-seal-archive-conservation-v1");
    result.put("inventorySha256", expectedSha256);
    result.put("claim", "ARCHIVE_BYTE_CONSERVATION_ONLY");
    result.set("roots", resultRoots);
    result.set("sourceInventory", sourceInventory.deepCopy());
    result.set("entries", resultEntries);
    return result;
  }

  /** Checks a normalized byte inventory; the original reports are hash-only provenance. */
  private static Map<String, ObjectNode> readArchiveBaseline(ArrayNode references) {
    if (references.isEmpty()) return null;
    if (references.size() != 1 || !(references.get(0) instanceof ObjectNode reference)) throw invalid();
    requireFields(reference, Set.of("file", "sha256", "entriesField", "memberCount"));
    if (!"entries".equals(text(reference, "entriesField"))
        || !reference.path("memberCount").isIntegralNumber()
        || !reference.path("memberCount").canConvertToInt() || reference.path("memberCount").intValue() < 0) throw invalid();
    String digest = text(reference, "sha256");
    requireHash(digest);
    byte[] bytes = boundedPrivateJson(absolutePrivatePath(text(reference, "file")));
    if (!digest.equals(sha256(bytes))) throw invalid();
    JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
    if (!(parsed instanceof ObjectNode document)) throw invalid();
    requireFields(document, Set.of("schemaVersion", "sourceInputs", "entries"));
    if (!"ontology-archive-baseline-v1".equals(text(document, "schemaVersion"))) throw invalid();
    for (JsonNode node : array(document, "sourceInputs")) {
      if (!(node instanceof ObjectNode source)) throw invalid();
      requireFields(source, Set.of("file", "sha256", "entriesField", "memberCount"));
      text(source, "entriesField");
      if (!source.path("memberCount").isIntegralNumber() || !source.path("memberCount").canConvertToInt()
          || source.path("memberCount").intValue() < 0) throw invalid();
      Path file = absolutePrivatePath(text(source, "file"));
      String sourceSha = text(source, "sha256");
      requireHash(sourceSha);
      try { verifyArchiveMember(file, Files.size(file), sourceSha); }
      catch (IOException | SecurityException failure) { throw invalid(); }
    }
    ArrayNode entries = array(document, "entries");
    if (entries.size() != reference.path("memberCount").intValue()) throw invalid();
    Map<String, ObjectNode> members = new LinkedHashMap<>();
    for (JsonNode node : entries) {
      if (!(node instanceof ObjectNode entry)) throw invalid();
      requireFields(entry, Set.of("rootId", "relativePath", "bytes", "sha256"));
      String rootId = text(entry, "rootId");
      String relative = text(entry, "relativePath");
      requireHash(text(entry, "sha256"));
      if (!entry.path("bytes").isIntegralNumber() || !entry.path("bytes").canConvertToLong()
          || entry.path("bytes").longValue() < 0 || members.putIfAbsent(rootId + "\0" + relative, entry) != null)
        throw invalid();
    }
    return members;
  }

  private static Path absolutePrivatePath(String value) {
    try {
      Path path = Path.of(value);
      if (!path.isAbsolute() || !path.equals(path.normalize()) || !value.equals(path.toString())) throw invalid();
      return path;
    } catch (RuntimeException failure) { throw invalid(); }
  }

  /** Locates one registered frozen file; this does not authenticate its decoded contents. */
  private static Path locateRegisteredFrozenJournal(
      Path declarationFile, String declarationSha256, ArtifactReference reference) {
    if (reference == null || !reference.artifactId().value().equals(FROZEN_PREFIX + reference.sha256().value()))
      throw invalid();
    requireHash(declarationSha256);
    String expectedSha = reference.sha256().value();
    byte[] bytes = boundedPrivateJson(declarationFile);
    if (!declarationSha256.equals(sha256(bytes))) throw invalid();
    JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
    if (!(parsed instanceof ObjectNode declaration)) throw invalid();
    requireFields(declaration, Set.of("schemaVersion", "claim", "roots", "sourceInventory", "entries", "baselineInventories"));
    if (!"ontology-semantic-archive-declaration-v1".equals(text(declaration, "schemaVersion"))
        || !"ARCHIVE_BYTE_CONSERVATION_ONLY".equals(text(declaration, "claim"))) throw invalid();
    Map<String, Path> roots = new LinkedHashMap<>();
    try {
      for (JsonNode node : array(declaration, "roots")) {
        if (!(node instanceof ObjectNode root)) throw invalid();
        requireFields(root, Set.of("rootId", "absolutePath"));
        String rootId = text(root, "rootId");
        Path path = absolutePrivatePath(text(root, "absolutePath"));
        if (!rootId.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}")
            || Files.isSymbolicLink(path) || !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)
            || roots.putIfAbsent(rootId, path.toRealPath()) != null) throw invalid();
      }
      Path selected = null;
      for (JsonNode node : array(declaration, "entries")) {
        if (!(node instanceof ObjectNode entry)) throw invalid();
        if (!expectedSha.equals(text(entry, "sha256"))) continue;
        String rootId = text(entry, "rootId");
        String relative = text(entry, "relativePath");
        Path root = roots.get(rootId);
        if (root == null || relative.startsWith("/") || relative.matches("^[a-zA-Z]:.*")
            || relative.contains("\\") || relative.indexOf('\0') >= 0
            || Arrays.stream(relative.split("/", -1)).anyMatch(part -> part.isEmpty() || part.equals(".") || part.equals(".."))) throw invalid();
        String[] parts = relative.split("/");
        if (parts.length < 2 || !"ontology-configurations".equals(parts[parts.length - 2])
            || !(expectedSha + ".json").equals(parts[parts.length - 1])) continue;
        Path file = root;
        for (int index = 0; index < parts.length; index++) {
          file = file.resolve(parts[index]);
          if (Files.isSymbolicLink(file)
              || (index < parts.length - 1 && !Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS))) throw invalid();
        }
        if (!file.startsWith(root) || selected != null || !entry.path("bytes").isIntegralNumber()
            || !entry.path("bytes").canConvertToLong() || entry.path("bytes").longValue() < 0) throw invalid();
        verifyArchiveMember(file, entry.path("bytes").longValue(), expectedSha);
        selected = file.getParent().getParent();
      }
      if (selected == null) throw invalid();
      return selected;
    } catch (IOException | SecurityException failure) { throw invalid(); }
  }

  /** Reads only an already initialized ledger and an existing completed physical request. */
  private static ObjectNode verifyExistingReadingLedger(
      Path journal, AnalysisRunId storeRun, ObjectNode budgetDeclaration, String completedPhysicalKey) {
    if (journal == null || storeRun == null || budgetDeclaration == null) throw invalid();
    requireFields(budgetDeclaration, Set.of("cohortId", "sourceBasisSha256",
        "completeGeneratedEntryIds", "maxStarts", "cohortMaxConcurrency"));
    String cohortId = text(budgetDeclaration, "cohortId");
    String basisSha = text(budgetDeclaration, "sourceBasisSha256");
    requireHash(cohortId);
    requireHash(basisSha);
    requireHash(completedPhysicalKey);
    List<String> entries = strictSortedStrings(array(budgetDeclaration, "completeGeneratedEntryIds"));
    if (entries.isEmpty()) throw invalid();
    int maxStarts = positiveInt(budgetDeclaration, "maxStarts");
    int maxConcurrency = positiveInt(budgetDeclaration, "cohortMaxConcurrency");
    try {
      Path actualJournal = journal.toRealPath();
      Path root = actualJournal.resolve("ontology-reading-budgets-v2");
      Path cohort = root.resolve(cohortId);
      if (Files.isSymbolicLink(root) || Files.isSymbolicLink(cohort)
          || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)
          || !Files.isDirectory(cohort, LinkOption.NOFOLLOW_LINKS)
          || !root.equals(root.toRealPath()) || !cohort.equals(cohort.toRealPath())) throw invalid();
      for (String file : List.of("reservation.lock", "initialization.json", "limits.json")) {
        Path path = cohort.resolve(file);
        if (Files.isSymbolicLink(path) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) throw invalid();
      }
      for (String directory : List.of("starts", "observed", "finished")) {
        Path path = cohort.resolve(directory);
        Path event = path.resolve(completedPhysicalKey + ".json");
        if (Files.isSymbolicLink(path) || !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)
            || Files.isSymbolicLink(event) || !Files.isRegularFile(event, LinkOption.NOFOLLOW_LINKS)) throw invalid();
      }
      var store = new PrivateModelJobResultStore(actualJournal, storeRun, "ontology-refinement");
      var binding = store.bindOntologyReadingBudget(basisSha, entries, maxStarts, maxConcurrency);
      if (!cohortId.equals(binding.cohortId()) || !basisSha.equals(binding.sourceBasisSha256())
          || binding.maxStarts() != maxStarts || binding.maxConcurrency() != maxConcurrency) throw invalid();
      ObjectNode snapshot = store.ontologyReadingBudget(binding);
      for (String name : List.of("starts", "observed", "finished")) {
        JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(
            boundedPrivateJson(cohort.resolve(name).resolve(completedPhysicalKey + ".json"))));
        if (!(parsed instanceof ObjectNode event)) throw invalid();
        requireFields(event, name.equals("starts")
            ? Set.of("schemaVersion", "cohortId", "sourceBasisSha256", "requestKey", "logicalRequestKey", "startNumber")
            : Set.of("schemaVersion", "cohortId", "sourceBasisSha256", "requestKey"));
        String schema = switch (name) {
          case "starts" -> "ontology-reading-start-v2";
          case "observed" -> "ontology-reading-observed-v2";
          default -> "ontology-reading-finished-v2";
        };
        if (!schema.equals(text(event, "schemaVersion")) || !cohortId.equals(text(event, "cohortId"))
            || !basisSha.equals(text(event, "sourceBasisSha256"))
            || !completedPhysicalKey.equals(text(event, "requestKey"))) throw invalid();
        if (name.equals("starts")) {
          requireHash(text(event, "logicalRequestKey"));
          if (positiveInt(event, "startNumber") > maxStarts) throw invalid();
        }
      }
      return snapshot;
    } catch (IOException | SecurityException failure) { throw invalid(); }
  }

  private static ObjectNode verifySealBudgetLedger(
      Path journal, ObjectNode verifiedScope, String expectedBasisSha256, AnalysisRunId ownerRunId,
      String reviewPhysicalKey, List<String> stableIdentities) {
    requireHash(expectedBasisSha256);
    if (!expectedBasisSha256.equals(text(verifiedScope, "sourceBasisSha256")) || stableIdentities == null) throw invalid();
    ObjectNode declaration = JsonNodeFactory.instance.objectNode();
    for (String field : List.of("cohortId", "sourceBasisSha256", "completeGeneratedEntryIds", "maxStarts", "cohortMaxConcurrency"))
      declaration.set(field, verifiedScope.path(field).deepCopy());
    ObjectNode snapshot = verifyExistingReadingLedger(journal, ownerRunId, declaration, reviewPhysicalKey);
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("cohortId", text(declaration, "cohortId"));
    result.put("sourceBasisSha256", expectedBasisSha256);
    result.set("readingSnapshot", snapshot);
    ArrayNode attempts = result.putArray("stableTargetAttempts");
    Set<String> seen = new java.util.HashSet<>();
    try {
      Path actualJournal = journal.toRealPath();
      Path root = actualJournal.resolve("ontology-refinement-budgets");
      if (Files.isSymbolicLink(root) || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)
          || !root.equals(root.toRealPath())) throw invalid();
      var store = new PrivateModelJobResultStore(actualJournal, ownerRunId, "ontology-refinement");
      for (String identity : stableIdentities) {
        requireHash(identity);
        Path scope = root.resolve(identity);
        Path directory = scope.resolve("record-attempts");
        Path lock = scope.resolve("reservation.lock");
        if (!seen.add(identity) || Files.isSymbolicLink(scope) || Files.isSymbolicLink(directory)
            || Files.isSymbolicLink(lock) || !Files.isDirectory(scope, LinkOption.NOFOLLOW_LINKS)
            || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)
            || !Files.isRegularFile(lock, LinkOption.NOFOLLOW_LINKS)) throw invalid();
        ObjectNode attempt = store.ontologyRefinementRecordAttemptSnapshot(identity, 3);
        if (!identity.equals(text(attempt, "stableIdentity"))
            || !identity.equals(text(attempt, "planIdSha256")) || positiveInt(attempt, "usedAttempts") < 1) throw invalid();
        attempts.add(attempt);
      }
    } catch (IOException | SecurityException failure) { throw invalid(); }
    return result;
  }

  private static byte[] boundedPrivateJson(Path file) {
    try {
      if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw invalid();
      try (var input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
        byte[] bytes = input.readNBytes(32 * 1_048_576 + 1);
        if (bytes.length > 32 * 1_048_576) throw invalid();
        return bytes;
      }
    } catch (IOException | SecurityException failure) {
      throw invalid();
    }
  }

  private static void verifyArchiveMember(Path file, long expectedBytes, String expectedSha) {
    try {
      if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw invalid();
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      long count = 0;
      try (var input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
        byte[] buffer = new byte[65_536];
        int read;
        while ((read = input.read(buffer)) != -1) {
          count = Math.addExact(count, read);
          if (count > expectedBytes) throw invalid();
          digest.update(buffer, 0, read);
        }
      }
      if (count != expectedBytes || !expectedSha.equals(java.util.HexFormat.of().formatHex(digest.digest()))) throw invalid();
    } catch (IOException | NoSuchAlgorithmException | SecurityException | ArithmeticException failure) {
      throw invalid();
    }
  }

  static boolean handles(Path config) {
    try {
      JsonNode document = readDocument(config);
      return document instanceof ObjectNode object
          && Set.of(CONFIG_SCHEMA, OntologyUsePublicationContract.USER_CONFIGURATION).contains(object.path("schemaVersion").asText());
    } catch (RuntimeException | IOException ignored) {
      return false;
    }
  }

  static int execute(
      Path configFile,
      String operation,
      List<String> options,
      PrintWriter output,
      PrintWriter errors) {
    try {
      Configuration configuration = Configuration.load(configFile);
      Arguments arguments = Arguments.parse(operation, options);
      return switch (arguments.operation()) {
        case START -> start(configuration, arguments, output);
        case EXECUTE -> executeStep(configuration, arguments, output);
        case INSPECT -> inspect(configuration, arguments, output);
        case ARTIFACT -> artifact(configuration, arguments, output);
      };
    } catch (OntologyInputFailure invalid) {
      errors.println("SOURCE_ANALYSIS_FAILED:CONFIGURATION_INVALID:" + invalid.getMessage());
      errors.flush();
      return 2;
    } catch (RuntimeException | IOException invalid) {
      // This boundary is intentionally non-diagnostic: public CLI output must not disclose
      // configured filesystem locations, source material, or authentication environment names.
      errors.println("SOURCE_ANALYSIS_FAILED:CONFIGURATION_INVALID");
      errors.flush();
      return 2;
    } finally {
      output.flush();
      errors.flush();
    }
  }

  private static int start(Configuration configuration, Arguments arguments, PrintWriter output)
      throws IOException {
    if (configuration.semanticUsePublication()
        && (!arguments.scoped() || arguments.target() == Target.REFINEMENT
            || !arguments.affectedTaskRefs().isEmpty())) throw invalid();
    if (arguments.target() == Target.SINGLE && arguments.firstRoundModelBatch() != null) {
      throw invalid();
    }
    if (arguments.target() == Target.REFINEMENT && arguments.refinementPlan() == null) {
      throw invalid();
    }
    if (arguments.target() != Target.REFINEMENT && arguments.refinementPlan() != null) {
      throw invalid();
    }

    SeparatedBusinessPlan separated = arguments.target() == Target.REFINEMENT
        ? SeparatedBusinessPlan.detect(arguments.refinementPlan()) : null;
    if (separated != null) {
      return startSeparatedBusiness(configuration, arguments, output, separated);
    }
    RefinementPlan refinementPlan =
        arguments.target() == Target.REFINEMENT
            ? RefinementPlan.load(arguments.refinementPlan())
            : null;
    boolean scopedRefinement =
        refinementPlan != null && (refinementPlan.isScopedBusinessView() || refinementPlan.isReviewedScopedBusinessView() || refinementPlan.isCanonicalRelationAdoption() || refinementPlan.isProtectedTargetCorrection() || refinementPlan.usesReferenceBindingContract());
    if (scopedRefinement && (arguments.scoped() || arguments.firstRoundModelBatch() != null)
        || (!arguments.scoped()
            && arguments.target().requiresFirstRound()
            && !scopedRefinement
            && arguments.firstRoundModelBatch() == null)) throw invalid();
    try (OpenedStores stores = OpenedStores.open(configuration)) {
      ModulePublicationReference first =
          !arguments.scoped() && arguments.target().requiresFirstRound() && !scopedRefinement
              ? reopenFirstRound(stores, arguments.firstRoundModelBatch())
              : null;
      Prepared prepared =
          arguments.scoped()
              ? prepareScoped(configuration, stores, arguments)
              : arguments.target() == Target.REFINEMENT
                  ? scopedRefinement
                      ? refinementPlan.isProtectedTargetCorrection() ? prepareProtectedByTarget(configuration, stores, refinementPlan)
                          : prepareScopedRefinement(configuration, stores, refinementPlan)
                      : prepareRefinement(configuration, stores, first, refinementPlan)
                  : prepareUseTaskReadings(configuration, stores, arguments.target(), first);
      if (arguments.nativeCorrectionGoal() != null) {
        JsonNode wire = CANONICAL.parseCanonical(ImmutableBytes.copyOf(readBytes(arguments.nativeCorrectionGoal())));
        if (!(wire instanceof ObjectNode goalWire)) throw invalid();
        prepared = attachNativeGoal(configuration, stores, prepared,
            org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.parse(goalWire));
      }
      ArtifactReference frozenRef = writeFrozen(configuration, prepared.frozen());
      OntologyRunInputs queuedInputs = prepared.inputs(frozenRef);
      RepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(stores.store());
      AnalysisRunRequest request =
          AnalysisRunRequest.ontology(queuedInputs, prepared.sourceBasis());
      AnalysisRunReference queued = agent.start(request);
      if (arguments.json()) {
        output.println(SourceAnalysisCliCommandResult.json("start", request, queued, null,
            arguments.scoped() ? scopedSummaryKinds(prepared.frozen, queuedInputs) : Set.of()));
      } else {
        output.printf("runId=%s%n", queued.runId().value());
        output.printf("lifecycleState=%s%n", queued.lifecycleState());
      }
      return 0;
    }
  }

  private record CurrentRecordPreparation(
      org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy policy,
      org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.VerifiedCurrentEditTarget target,
      VerifiedSourceTextSet sources, CurrentRecordPublicationStore sourceStore,
      ObjectNode branch, boolean newRequest, boolean scopedFast,
      OntologyRefinementInput.Scope scope, OntologyRefinementInput.Budget budget,
      OntologyUseExecutionContext.ScopedReadingBudgetProof budgetProof, ObjectNode binding) {}

  private static ImmutableBytes readCurrentCorrectionFile(SeparatedFileDeclaration declaration) throws IOException {
    if (Files.isSymbolicLink(declaration.file())) throw invalid();
    Path actual = realRegularFile(declaration.file(), false);
    long length = Files.size(actual);
    if (length < 1 || length > 32L * 1024 * 1024) throw invalid();
    byte[] bytes;
    try (var stream = Files.newInputStream(actual, LinkOption.NOFOLLOW_LINKS)) {
      bytes = stream.readNBytes(32 * 1024 * 1024 + 1);
    }
    if (bytes.length != length || !sha256(bytes).equals(declaration.sha256())) throw invalid();
    return ImmutableBytes.copyOf(bytes);
  }

  private static ObjectNode currentCorrectionObject(ImmutableBytes bytes) {
    JsonNode parsed = CANONICAL.parseStrictJson(bytes);
    if (!(parsed instanceof ObjectNode value)) throw invalid();
    return value;
  }

  private static void precheckCurrentAcceptance(SeparatedBusinessPlan plan) throws IOException {
    if (!plan.currentRecordCorrection()) return;
    ObjectNode item = (ObjectNode) array(plan.document(), "currentRecordCorrections").get(0);
    if (!item.has("adoptSavedPatch")) return;
    ObjectNode branch = object(item, "adoptSavedPatch");
    ObjectNode acceptance;
    try {
      acceptance = currentCorrectionObject(readCurrentCorrectionFile(
          SeparatedFileDeclaration.parse(object(branch, "acceptance"))));
    } catch (IllegalArgumentException malformed) {
      throw new IllegalArgumentException("CURRENT_ACCEPTANCE_DECLARATION_INVALID");
    }
    org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection.precheckAcceptanceDeclaration(
        acceptance, object(branch, "candidate"), text(branch, "expectedAuthor"),
        text(branch, "expectedCurrentEditBeforeSha256"), text(branch, "expectedViewBeforeSha256"));
  }

  /** Read only the receipt-verified v25 log, without reopening the inherited publication tree. */
  private static ObjectNode currentCorrectionSummaryBinding(OpenedStores stores,
      SeparatedBusinessPlan plan, AnalysisRunId runId, OntologyRunOutput output) {
    if (output == null || output.catalogCheckpoint() == null
        || !runId.equals(output.catalogCheckpoint().address().runId())) throw invalid();
    var selected = stores.outputModules().readVerifiedPublicationBytes(output.catalogCheckpoint(),
        Set.of(OntologyCatalogPublisher.REFINEMENT_FILE));
    if (!"v25".equals(selected.receipt().moduleVersion()) || selected.payloads().size() != 1) throw invalid();
    var payload = selected.payloads().get(0);
    if (!OntologyCatalogPublisher.REFINEMENT_FILE.equals(payload.descriptor().fileName())
        || !OntologyCatalogPublisher.REFINEMENT_TYPE.equals(payload.descriptor().artifactType())
        || !"ontology-current-business-view-log-v3".equals(payload.descriptor().schemaVersion())) throw invalid();
    List<ObjectNode> rows = OntologyPublicationSupport.parseCanonicalJsonl(payload.bytes());
    if (rows.size() != 2 || !"HEADER".equals(text(rows.get(0), "recordKind"))
        || !"CURRENT_RECORD_BINDING".equals(text(rows.get(1), "recordKind"))
        || !"ontology-current-business-view-log-v3".equals(text(rows.get(1), "schemaVersion"))) throw invalid();
    ObjectNode row = rows.get(1);
    ObjectNode correction = object(row, "currentRecordCorrection");
    if (!sha256(CANONICAL.encodeCanonical(correction).copyToByteArray())
            .equals(text(row, "currentRecordCorrectionSha256"))
        || !runId.value().equals(text(correction, "publicationRunId"))
        || !sameCanonical(object(correction, "baseViewCheckpoint"), OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()))
        || !sameCanonical(object(correction, "handoffCheckpoint"), OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))) throw invalid();
    ObjectNode item = (ObjectNode) array(plan.document(), "currentRecordCorrections").get(0);
    String mode = item.has("newRequest") ? "newRequest" : "adoptSavedPatch";
    ObjectNode branch = object(item, mode);
    if (!mode.equals(text(object(correction, "execution"), "mode"))
        || !text(object(branch, "policy"), "sha256").equals(
            text(object(object(correction, "sourceReferences"), "policy"), "sha256"))) throw invalid();
    ObjectNode candidate = object(correction, "candidate");
    if ("newRequest".equals(mode)) {
      if (!runId.value().equals(text(candidate, "runId"))) throw invalid();
    } else {
      ObjectNode declared = object(branch, "candidate");
      for (String field : List.of("runId", "taskKey", "inputFingerprint", "outcomeSha256", "rawSha256", "afterSha256"))
        if (!text(declared, field).equals(text(candidate, field))) throw invalid();
      if (!text(branch, "expectedCurrentEditBeforeSha256").equals(text(correction, "currentEditBeforeSha256"))
          || !text(branch, "expectedViewBeforeSha256").equals(text(correction, "viewBeforeSha256"))
          || !text(object(branch, "acceptance"), "sha256").equals(
              text(object(object(correction, "sourceReferences"), "acceptance"), "sha256"))) throw invalid();
    }
    return correction.deepCopy();
  }

  private static PrivateModelJobResultStore currentCorrectionControlStore(Configuration configuration,
      AnalysisRunId runId) {
    return new PrivateModelJobResultStore(configuration.journalDirectory(), runId,
        "ontology-current-correction-control");
  }

  private static String currentCorrectionSummary(Configuration configuration, OpenedStores stores,
      String operation, AnalysisRunRequest request, AnalysisRunReference run,
      org.sourceanalysis.app.runtime.AnalysisRunOutput output, SeparatedBusinessPlan plan) throws IOException {
    ObjectNode correction = null;
    ObjectNode failure = currentCorrectionControlFailure(
        currentCorrectionControlStore(configuration, run.runId()), run, plan.sha256());
    if (run.lifecycleState() == org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED) {
      correction = currentCorrectionSummaryBinding(stores, plan, run.runId(),
          output == null ? null : output.ontologyOutput());
    }
    return SourceAnalysisCliCommandResult.currentCorrectionJson(operation, request, run, output,
        plan.document(), correction, failure);
  }

  private static ObjectNode currentCorrectionControlFailure(PrivateModelJobResultStore control,
      AnalysisRunReference run, String planSha256) {
    if (control == null || run == null || planSha256 == null
        || !planSha256.matches("[0-9a-f]{64}")
        || !control.isBoundTo(run.runId(), "ontology-current-correction-control")) throw invalid();
    ObjectNode failure = control.readTerminalFailure("control").orElse(null);
    if (failure != null && (run.lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED
        || !run.runId().value().equals(text(failure, "runId"))
        || !planSha256.equals(text(failure, "planSha256")))) throw invalid();
    return failure;
  }

  private static String currentCorrectionFailureReason(Configuration configuration,
      SeparatedBusinessPlan plan, AnalysisRunId runId, RuntimeException failure) {
    ObjectNode item = (ObjectNode) array(plan.document(), "currentRecordCorrections").get(0);
    if (item.has("newRequest")) {
      try {
        ObjectNode branch = object(item, "newRequest");
        var file = SeparatedFileDeclaration.parse(object(branch, "policy"));
        var policy = OntologyRecordCorrectionPolicy.reopenCurrent(
            currentCorrectionObject(readCurrentCorrectionFile(file)));
        var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), runId, "ontology-refinement");
        var origin = journal.ontologyRefinementRecordAttemptOrigin(policy.originAnchor().stableIdentity(),
            policy.nextRecipe().round(), 3);
        if (origin.isPresent() && runId.value().equals(text(origin.get(), "runId"))) {
          var outcome = journal.readOntologyOutcome(text(origin.get(), "taskKey"));
          if (outcome.isPresent()) {
            ObjectNode saved = outcome.get();
            JsonNode metadata = saved.path("metadata");
            if (metadata.path("requestStarted").isBoolean() && metadata.path("requestStarted").booleanValue()
                && metadata.path("requestEnded").isBoolean() && metadata.path("requestEnded").booleanValue()
                && metadata.path("structureValid").isBoolean() && !metadata.path("structureValid").booleanValue()
                && saved.path("diagnostics").isArray() && !saved.path("diagnostics").isEmpty()) {
              for (JsonNode diagnostic : saved.path("diagnostics")) {
                String code = diagnostic.path("code").asText();
                if (Set.of("INVALID_JSON", "ONTOLOGY_REFINEMENT_RESPONSE_INVALID",
                    "ONTOLOGY_REFINEMENT_RESPONSE_NOT_OBJECT", "ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID")
                    .contains(code) && "COMPLETE".equals(saved.path("rawResponse").path("status").asText()))
                  return "CURRENT_CORRECTION_RESPONSE_INVALID";
                if (Set.of("UNKNOWN", "REQUEST_TIMEOUT", "RESPONSE_BUDGET_EXCEEDED").contains(code))
                  return "CURRENT_CORRECTION_PROVIDER_FAILED";
              }
            }
          }
        }
      } catch (IOException | RuntimeException unavailable) {
        // No authenticated terminal outcome: retain the control-path reason below.
      }
    }
    for (Throwable cause = failure; cause != null && cause.getCause() != cause; cause = cause.getCause()) {
      if (cause instanceof org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection.AcceptanceMismatchException)
        return "CURRENT_PATCH_ACCEPTANCE_MISMATCH";
    }
    return "CURRENT_CORRECTION_EXECUTION_FAILED";
  }

  private static void saveCurrentCorrectionControlFailure(Configuration configuration, OpenedStores stores,
      SeparatedBusinessPlan plan, AnalysisRunId runId, RuntimeException failure) {
    var control = currentCorrectionControlStore(configuration, runId);
    if (control.readTerminalFailure("control").isPresent()) return;
    ObjectNode receipt = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-current-correction-control-failure-v1")
        .put("runId", runId.value()).put("planSha256", plan.sha256())
        .put("reasonCode", currentCorrectionFailureReason(configuration, plan, runId, failure));
    ObjectNode inherited = null;
    try {
      var original = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(),
          plan.baseViewCheckpoint().address().runId());
      OntologyRunOutput output = original.isPresent() ? original.get().ontologyOutput() : null;
      if (output != null && plan.baseViewCheckpoint().equals(output.catalogCheckpoint())) {
        inherited = JsonNodeFactory.instance.objectNode()
            .put("executionComplete", output.executionComplete())
            .put("contractComplete", output.contractComplete())
            .put("semanticReviewState", output.semanticReviewState());
        inherited.putNull("admissionState");
      }
    } catch (RuntimeException unavailable) {
      // An unavailable parent output does not establish inherited status.
    }
    if (inherited == null) receipt.putNull("inheritedSource");
    else receipt.set("inheritedSource", inherited);
    control.writeTerminalFailure("control", receipt);
  }

  private static CurrentRecordPreparation prepareCurrentRecordCorrection(Configuration configuration,
      OpenedStores stores, SeparatedBusinessPlan plan, SelectedSourceBasis basis, AnalysisRunId sourceRun) throws IOException {
    if (!plan.currentRecordCorrection() || basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1
        || basis.preparedSource() == null) throw invalid();
    precheckCurrentAcceptance(plan);
    ObjectNode item = (ObjectNode) array(plan.document(), "currentRecordCorrections").get(0);
    boolean newRequest = item.has("newRequest");
    ObjectNode branch = object(item, newRequest ? "newRequest" : "adoptSavedPatch");
    var policyFile = SeparatedFileDeclaration.parse(object(branch, "policy"));
    ImmutableBytes policyBytes = readCurrentCorrectionFile(policyFile);
    var policy = OntologyRecordCorrectionPolicy.reopenCurrent(currentCorrectionObject(policyBytes));
    boolean scopedFast = object(policy.nextRecipe().taskTemplate(), "modelConfiguration").path("fastMode").asBoolean(false);
    ObjectNode providerIdentity = newRequest
        ? providerExecutionIdentity(configuration, true, scopedFast).identity() : null;
    verifyCurrentProviderBinding(newRequest, scopedFast, policy.nextRecipe().taskTemplate(), providerIdentity);
    List<OntologyCurrentRecordAuthentication.SavedPolicy> history = new ArrayList<>();
    for (JsonNode raw : array(item, "historicalPolicies")) {
      if (!(raw instanceof ObjectNode entry)) throw invalid();
      var file = SeparatedFileDeclaration.parse(entry);
      ImmutableBytes bytes = readCurrentCorrectionFile(file);
      history.add(new OntologyCurrentRecordAuthentication.SavedPolicy(file.file().getFileName().toString(),
          bytes, OntologyRecordCorrectionPolicy.reopenProtectedV4(currentCorrectionObject(bytes))));
    }
    List<String> paths = OntologyCurrentRecordAuthentication.sourcePaths(policy, history);
    VerifiedSourceTextSet sources = refinementSourceReader(stores).reopen(
        new VerifiedSourceInventoryReference(basis.preparedSource().publication()), paths);
    var sourceStore = new CurrentRecordPublicationStore(configuration, stores, basis);
    var target = OntologyCurrentRecordAuthentication.authenticate(sourceStore, policy, history, sources,
        configuration.journalDirectory(), plan.baseViewCheckpoint(), plan.semanticHandoffCheckpoint());
    List<String> tasks = strictSortedStrings(array(target.publishedScope(), "taskRefs"));
    ArrayNode taskWire = JsonNodeFactory.instance.arrayNode();
    tasks.forEach(taskWire::add);
    var scope = new OntologyRefinementInput.Scope(
        sha256(CANONICAL.encodeCanonical(taskWire).copyToByteArray()), tasks);
    String policyHash = sha256(CANONICAL.encodeCanonical(policy.toJson()).copyToByteArray());
    var budget = new OntologyRefinementInput.Budget("current-record:" + policyHash, 1, 1, 0);
    var material = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.prepareCurrentPatchV4(policy, sources);
    ObjectNode map = material.sourceMap();
    map.putObject("recordCorrection").put("stableIdentity", target.stableIdentity()).put("round", policy.nextRecipe().round());
    OntologyUseExecutionContext.ScopedReadingBudgetProof proof = null;
    if (newRequest) {
      var selected = sourceStore.readingMetadata();
      proof = scopedRefinementBudgetProof(configuration, selected.budget(),
          strictSortedStrings(selected.scopeReceiptEntryIds()), selected.originalJournalDirectory(), basis, sourceRun, budget);
    } else if (!target.fullCurrentSha256().equals(text(branch, "expectedCurrentEditBeforeSha256"))
        || !target.publicCurrentSha256().equals(text(branch, "expectedViewBeforeSha256"))) throw invalid();
    ObjectNode binding = JsonNodeFactory.instance.objectNode();
    binding.put("schemaVersion", "ontology-current-record-execution-binding-v1");
    binding.put("mode", newRequest ? "newRequest" : "adoptSavedPatch");
    binding.put("stableIdentity", target.stableIdentity());
    binding.put("policyFileSha256", policyFile.sha256());
    binding.put("policySha256", policyHash);
    binding.put("retainedNativeBeforeSha256", target.retainedNativeSha256());
    binding.put("currentEditBeforeSha256", target.fullCurrentSha256());
    binding.put("viewBeforeSha256", target.publicCurrentSha256());
    binding.put("projectionInputsSha256", sha256(CANONICAL.encodeCanonical(target.projectionInputWitnesses()).copyToByteArray()));
    binding.put("sourceTextsSha256", currentSourceTextIdentity(sources));
    binding.put("materialSha256", sha256(CANONICAL.encodeCanonical(material.input()).copyToByteArray()));
    binding.put("outputSchemaSha256", sha256(CANONICAL.encodeCanonical(material.schema()).copyToByteArray()));
    binding.put("sourceMapSha256", sha256(CANONICAL.encodeCanonical(map).copyToByteArray()));
    binding.put("systemInstructionsSha256", sha256(material.request().systemInstructions().getBytes(StandardCharsets.UTF_8)));
    binding.put("presentedPromptSha256", sha256(material.request().presentedPrompt().getBytes(StandardCharsets.UTF_8)));
    binding.set("scope", OntologyPublicationSupport.metadataNode(scope));
    binding.set("budget", OntologyPublicationSupport.metadataNode(budget));
    binding.set("sharedBudget", proof == null ? JsonNodeFactory.instance.nullNode() : OntologyPublicationSupport.metadataNode(proof));
    binding.set("providerExecutionIdentity", newRequest
        ? providerIdentity : JsonNodeFactory.instance.nullNode());
    return new CurrentRecordPreparation(policy, target, sources, sourceStore, branch.deepCopy(),
        newRequest, scopedFast, scope, budget, proof, binding);
  }

  private static String currentSourceTextIdentity(VerifiedSourceTextSet sources) {
    ObjectNode identity = JsonNodeFactory.instance.objectNode();
    identity.put("snapshotId", sources.snapshotId()).put("inventoryScopeKind", sources.inventoryScopeKind())
        .put("repositoryCompletionEligible", sources.repositoryCompletionEligible());
    identity.set("capabilityProfileRef", referenceNode(sources.capabilityProfileRef()));
    identity.set("sourceInventoryRef", referenceNode(sources.sourceInventoryRef()));
    identity.set("verifiedSnapshotRef", referenceNode(sources.verifiedSnapshotRef()));
    identity.set("controls", controlsNode(sources.controls()));
    ArrayNode documents = identity.putArray("documents");
    for (var doc : sources.documents()) documents.addObject().put("fileId", doc.fileId().value())
        .put("path", doc.path()).put("gitMode", doc.gitMode()).put("mediaType", doc.mediaType())
        .put("sizeBytes", doc.sizeBytes()).put("sha256", doc.sha256().value());
    return sha256(CANONICAL.encodeCanonical(identity).copyToByteArray());
  }

  private static void verifyCurrentProviderBinding(boolean newRequest, boolean scopedFast,
      ObjectNode task, ObjectNode providerIdentity) {
    if (!newRequest) return;
    if (scopedFast) verifyScopedFastTaskModelConfiguration(task, providerIdentity);
    else verifyScopedNormalTaskModelConfiguration(task, providerIdentity);
  }

  private static org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection.Evaluation
      evaluateCurrentSaved(Configuration configuration, CurrentRecordPreparation prepared,
          AnalysisRunId publicationRun) throws IOException {
    AnalysisRunId candidateRun = prepared.newRequest() ? publicationRun
        : AnalysisRunId.parse(text(object(prepared.branch(), "candidate"), "runId"));
    ObjectNode acceptance = null;
    String author = null;
    if (!prepared.newRequest()) {
      acceptance = currentCorrectionObject(readCurrentCorrectionFile(
          SeparatedFileDeclaration.parse(object(prepared.branch(), "acceptance"))));
      author = text(prepared.branch(), "expectedAuthor");
    }
    var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), candidateRun, "ontology-refinement");
    var evaluation = org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection.evaluateSaved(
        prepared.target(), prepared.policy(), prepared.sources(), candidateRun, journal, acceptance, author);
    if (!prepared.newRequest()) {
      ObjectNode declared = object(prepared.branch(), "candidate");
      ObjectNode actual = evaluation.candidateReceipt();
      for (String field : List.of("runId", "taskKey", "inputFingerprint", "outcomeSha256", "rawSha256", "afterSha256"))
        if (!text(declared, field).equals(text(actual, field))) throw invalid();
    }
    return evaluation;
  }

  private static ObjectNode currentCorrectionSourceReferences(SeparatedBusinessPlan plan,
      CurrentRecordPreparation prepared,
      org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection.Evaluation evaluation) {
    ObjectNode references = JsonNodeFactory.instance.objectNode();
    references.put("schemaVersion", "ontology-current-record-source-references-v1");
    ObjectNode item = (ObjectNode) array(plan.document(), "currentRecordCorrections").get(0);
    ObjectNode branch = object(item, prepared.newRequest() ? "newRequest" : "adoptSavedPatch");
    var policy = SeparatedFileDeclaration.parse(object(branch, "policy"));
    references.putObject("policy").put("fileName", policy.file().getFileName().toString()).put("sha256", policy.sha256());
    ArrayNode history = references.putArray("historicalPolicies");
    for (JsonNode raw : array(item, "historicalPolicies")) {
      var file = SeparatedFileDeclaration.parse((ObjectNode) raw);
      history.addObject().put("fileName", file.file().getFileName().toString()).put("sha256", file.sha256());
    }
    references.put("sourceTextsSha256", text(prepared.binding(), "sourceTextsSha256"));
    references.put("projectionInputsSha256", text(prepared.binding(), "projectionInputsSha256"));
    references.set("candidate", evaluation.candidateReceipt());
    if (prepared.newRequest()) references.putNull("acceptance");
    else {
      var file = SeparatedFileDeclaration.parse(object(branch, "acceptance"));
      references.putObject("acceptance").put("fileName", file.file().getFileName().toString()).put("sha256", file.sha256());
    }
    return references;
  }

  private static ConfiguredByTargetCorrectionVerifier currentCorrectionVerifier(
      Configuration configuration, SeparatedBusinessPlan plan, CurrentRecordPreparation prepared,
      AnalysisRunId publicationRun,
      org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection.Evaluation verifiedEvaluation) {
    return new ConfiguredByTargetCorrectionVerifier(saved -> {
      try {
        var evaluation = verifiedEvaluation != null ? verifiedEvaluation
            : evaluateCurrentSaved(configuration, prepared, publicationRun);
        ObjectNode wrapper = evaluation.wrapper();
        ObjectNode expected = object(wrapper, "currentRecordCorrection");
        expected.put("publicationRunId", publicationRun.value());
        expected.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()));
        expected.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()));
        expected.put("sourceScopeSha256", sha256(CANONICAL.encodeCanonical(evaluation.publishedScope()).copyToByteArray()));
        expected.put("sourceBasisSha256", sha256(CANONICAL.encodeCanonical(
            OntologyPublicationSupport.metadataNode(evaluation.sourceBasis())).copyToByteArray()));
        expected.set("sourceReferences", currentCorrectionSourceReferences(plan, prepared, evaluation));
        ObjectNode execution = object(saved, "execution");
        requireFields(execution, Set.of("tasks", "modelStarts", "mode"));
        if (!(execution.get("modelStarts").isIntegralNumber()) || !execution.get("modelStarts").canConvertToInt()) throw invalid();
        int starts = execution.get("modelStarts").intValue();
        if (prepared.newRequest()) {
          if (!"newRequest".equals(text(execution, "mode")) || starts < 0 || starts > 1
              || array(execution, "tasks").size() != 1
              || !text(evaluation.candidateReceipt(), "taskKey").equals(array(execution, "tasks").get(0).asText())) throw invalid();
        } else if (!"adoptSavedPatch".equals(text(execution, "mode")) || starts != 0 || !array(execution, "tasks").isEmpty()) throw invalid();
        expected.set("execution", execution.deepCopy());
        if (!sameCanonical(expected, saved)) throw invalid();
        wrapper.set("currentRecordCorrection", expected);
        return new ConfiguredByTargetCorrectionVerifier.Verified(wrapper,
            prepared.sourceStore().upstreamFor(evaluation.upstreamRefs()), evaluation.originalOutput());
      } catch (IOException invalidSource) { throw invalid(); }
    });
  }

  private static OntologyRunOutput executeCurrentRecordCorrection(Configuration configuration,
      OpenedStores stores, SeparatedBusinessPlan plan, ObjectNode execution,
      PersistedAnalysisRunRequest source, AnalysisRunId runId, ArtifactControls controls) throws IOException {
    var prepared = prepareCurrentRecordCorrection(configuration, stores, plan,
        source.request().selectedSourceBasis(), source.analysisRun().runId());
    if (!sameCanonical(prepared.binding(), object(execution, "currentBinding"))) throw invalid();
    int starts = 0;
    if (prepared.newRequest()) {
      var config = modelConfiguration(configuration, runId, source.request().ontologyInputs().profile(),
          object(prepared.binding(), "providerExecutionIdentity"), true, prepared.scopedFast());
      var binding = config.binding("ontologyEntryPair", 0);
      Map<String, Integer> caps = new LinkedHashMap<>();
      config.providers().forEach((key, provider) -> caps.put(key, Math.min(provider.maxConcurrentJobs(), 1)));
      var executor = new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1, caps);
      var journal = new PrivateModelJobResultStore(config.journalDirectory(), runId, "ontology-refinement");
      var budgetProof = prepared.budgetProof();
      var readingBudget = journal.bindOntologyReadingBudget(budgetProof.sourceBasisSha256(), budgetProof.completeGeneratedEntryIds(),
          budgetProof.maxStarts(), budgetProof.cohortMaxConcurrency());
      if (!readingBudget.cohortId().equals(budgetProof.cohortId())) throw invalid();
      var refiner = new org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner(binding, executor, journal);
      var result = org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection.executeNew(
          prepared.target(), prepared.policy(), prepared.sources(), runId, journal, prepared.scope(), prepared.budget(),
          readingBudget, refiner, prepared.scopedFast());
      starts = result.modelStarts();
    }
    var evaluation = evaluateCurrentSaved(configuration, prepared, runId);
    ObjectNode receipt = object(evaluation.wrapper(), "currentRecordCorrection");
    receipt.put("publicationRunId", runId.value());
    receipt.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()));
    receipt.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()));
    receipt.put("sourceScopeSha256", sha256(CANONICAL.encodeCanonical(evaluation.publishedScope()).copyToByteArray()));
    receipt.put("sourceBasisSha256", sha256(CANONICAL.encodeCanonical(OntologyPublicationSupport.metadataNode(evaluation.sourceBasis())).copyToByteArray()));
    receipt.set("sourceReferences", currentCorrectionSourceReferences(plan, prepared, evaluation));
    ObjectNode work = receipt.putObject("execution");
    work.put("mode", prepared.newRequest() ? "newRequest" : "adoptSavedPatch").put("modelStarts", starts);
    ArrayNode tasks = work.putArray("tasks");
    if (prepared.newRequest()) tasks.add(text(evaluation.candidateReceipt(), "taskKey"));
    var verifier = currentCorrectionVerifier(configuration, plan, prepared, runId, evaluation);
    var publication = new org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher(
        stores.outputModules(), stores.evidenceSteps(), stores.outputModules(), controls)
        .publishCurrentRecordCorrection(runId, controls, receipt, verifier);
    OntologyRunOutput original = evaluation.originalOutput();
    return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null, publication.checkpoint(),
        original.evidencePublication(), original.sourceBasis(), original.manifestFingerprint(), original.executionComplete(),
        original.contractComplete(), original.requiredScopeComplete(), original.semanticReviewState());
  }

  /** Checks declarations only; the source reader and catalog still authenticate every selection. */
  private static void validateScopedLiveScope(ObjectNode scope) {
    Set<String> rootFields = new LinkedHashSet<>(Set.of("schemaVersion", "scopes", "sourceUnits"));
    if (scope.has("historicalAccounting")) rootFields.add("historicalAccounting");
    requireFields(scope, rootFields);
    if (scope.has("historicalAccounting")) {
      ObjectNode history = object(scope, "historicalAccounting");
      requireFields(history, Set.of("configuration", "sourceManifest"));
      SeparatedFileDeclaration.parse(object(history, "configuration"));
      SeparatedFileDeclaration.parse(object(history, "sourceManifest"));
    }
    String scopeSchema = text(scope, "schemaVersion");
    boolean liveV3 = "ontology-scoped-live-scope-v3".equals(scopeSchema);
    boolean liveV2 = liveV3 || "ontology-scoped-live-scope-v2".equals(scopeSchema);
    if (!liveV2 && !"ontology-scoped-live-scope-v1".equals(scopeSchema)) throw invalid();
    Set<String> sources = new LinkedHashSet<>();
    for (JsonNode node : array(scope, "sourceUnits")) {
      if (!(node instanceof ObjectNode unit)) throw invalid();
      requireFields(unit, Set.of("id", "relativePath", "sourceSha256", "lineStart", "lineEnd", "bodySha256"));
      if (!sources.add(text(unit, "id"))) throw invalid();
      text(unit, "relativePath"); requireHash(text(unit, "sourceSha256")); requireHash(text(unit, "bodySha256"));
      int start = positiveInt(unit, "lineStart"), end = positiveInt(unit, "lineEnd");
      if (end < start) throw invalid();
    }
    if (sources.isEmpty() || array(scope, "scopes").isEmpty()) throw invalid();
    Set<String> scopeRefs = new LinkedHashSet<>(), questions = new LinkedHashSet<>(), correctionRefs = new LinkedHashSet<>(), budgetTargets = new LinkedHashSet<>();
    for (JsonNode node : array(scope, "scopes")) {
      if (!(node instanceof ObjectNode group)) throw invalid();
      Set<String> groupFields = new LinkedHashSet<>(Set.of("scopeRef", "recordRefs", "questions", "allowedChanges", "sourceRefs", "correctionRecordRef"));
      if (group.has("supplementSources")) groupFields.add("supplementSources");
      if (liveV3 && group.has("evidenceReplacements")) groupFields.add("evidenceReplacements");
      requireFields(group, groupFields);
      if (!scopeRefs.add(text(group, "scopeRef"))) throw invalid();
      Set<String> records = liveTextSet(array(group, "recordRefs"));
      Set<String> selectedSources = liveTextSet(array(group, "sourceRefs"));
      if (records.isEmpty() || selectedSources.isEmpty() || !sources.containsAll(selectedSources)) throw invalid();
      JsonNode correction = group.get("correctionRecordRef");
      if (!correction.isNull() && (!correction.isTextual() || !records.contains(correction.asText()) || !correctionRefs.add(correction.asText()))) throw invalid();
      if (array(group, "questions").isEmpty()) throw invalid();
      Map<String, Set<String>> questionOperations = new LinkedHashMap<>();
      for (JsonNode q : array(group, "questions")) {
        if (!(q instanceof ObjectNode question)) throw invalid();
        requireFields(question, Set.of("questionRef", "targetRefs", "requestedFacets", "operationRefs", "problem"));
        if (!questions.add(text(question, "questionRef"))) throw invalid();
        Set<String> targets = liveTextSet(array(question, "targetRefs"));
        if (targets.isEmpty() || !records.containsAll(targets)) throw invalid();
        liveTextSet(array(question, "requestedFacets"));
        questionOperations.put(text(question, "questionRef"), liveTextSet(array(question, "operationRefs"))); text(question, "problem");
      }
      if (!correction.isNull()) {
        boolean targeted = false;
        for (JsonNode q : array(group, "questions")) for (JsonNode ref : q.path("targetRefs"))
          if (correction.asText().equals(ref.asText())) targeted = true;
        if (!targeted) throw invalid();
      }
      if (group.has("supplementSources")) {
        Set<String> supplementRefs = new LinkedHashSet<>();
        for (JsonNode item : array(group, "supplementSources")) {
          if (!(item instanceof ObjectNode supplement)) throw invalid();
          requireFields(supplement, Set.of("sourceRef", "questionRefs", "operationRefs"));
          String ref = text(supplement, "sourceRef");
          Set<String> qs = liveTextSet(array(supplement, "questionRefs"));
          Set<String> ops = liveTextSet(array(supplement, "operationRefs"));
          if (!sources.contains(ref) || selectedSources.contains(ref) || !supplementRefs.add(ref)
              || qs.isEmpty() || !questionOperations.keySet().containsAll(qs)) throw invalid();
          for (String q : qs) if (!questionOperations.get(q).containsAll(ops)) throw invalid();
        }
      }
      if (group.has("evidenceReplacements")) {
        Set<String> selected = new LinkedHashSet<>(), replacementQuestions = new LinkedHashSet<>();
        for (JsonNode item : array(group, "evidenceReplacements")) {
          if (!(item instanceof ObjectNode replacement)) throw invalid();
          requireFields(replacement, Set.of("questionRef", "oldItemRef", "oldCitationIndex"));
          String question = text(replacement, "questionRef"), old = text(replacement, "oldItemRef");
          JsonNode index = replacement.path("oldCitationIndex");
          if (!questionOperations.containsKey(question) || !replacementQuestions.add(question)
              || !index.isIntegralNumber() || !index.canConvertToInt() || index.intValue() < 0
              || !selected.add(old + "\n" + index.intValue())) throw invalid();
        }
      }
      Set<String> changeRefs = new LinkedHashSet<>(), editableRefs = new LinkedHashSet<>(); int editableTargets = 0;
      for (JsonNode c : array(group, "allowedChanges")) {
        if (!(c instanceof ObjectNode change)) throw invalid();
        requireFields(change, Set.of("recordRef", "fields", "statementKinds"));
        String ref = text(change, "recordRef");
        if (!records.contains(ref) || !changeRefs.add(ref)) throw invalid();
        Set<String> fields = liveTextSet(array(change, "fields"));
        Set<String> kinds = liveTextSet(array(change, "statementKinds"));
        if (!Set.of("meaning", "name", "identity", "businessUnit", "valueType", "owners").containsAll(fields)
            || !(liveV2 ? Set.of("RECORD_FIELD", "OBJECT_BOUNDARY", "RELATION_FACT", "RELATION_FACET", "DISPLAY_SUGGESTION")
                : Set.of("RECORD_FIELD")).containsAll(kinds)) throw invalid();
        if ((!fields.isEmpty() && kinds.contains("RECORD_FIELD"))
            || (liveV2 && kinds.stream().anyMatch(kind -> !"RECORD_FIELD".equals(kind)))) { editableTargets++; editableRefs.add(ref); }
      }
      if (editableTargets > 1 || (!correction.isNull() && !editableRefs.isEmpty() && !editableRefs.contains(correction.asText()))) throw invalid();
      String budgetTarget = !correction.isNull() ? correction.asText() : editableRefs.stream().findFirst().orElse(null);
      if (budgetTarget != null && !budgetTargets.add(budgetTarget)) throw invalid();
    }
  }

  private static Set<String> liveTextSet(ArrayNode values) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode value : values)
      if (!value.isTextual() || value.asText().isBlank() || !result.add(value.asText())) throw invalid();
    return result;
  }

  private static boolean liveEditableChange(ObjectNode change, boolean extended) {
    Set<String> kinds = liveTextSet(array(change, "statementKinds"));
    return (!array(change, "fields").isEmpty() && kinds.contains("RECORD_FIELD"))
        || (extended && kinds.stream().anyMatch(kind -> !"RECORD_FIELD".equals(kind)));
  }

  private record LiveScopePreparation(ObjectNode declaration, ObjectNode selection,
      ObjectNode sourceProjection, ObjectNode providerIdentity, ArrayNode replacementWitnesses) {}

  private static boolean liveParentVersionAllowed(String planSchema, String parentSchema) {
    return "ontology-refinement-plan-v22".equals(planSchema) && SAVED_SCOPED_CORRECTIONS_SCHEMA.equals(parentSchema)
        || "ontology-refinement-plan-v23".equals(planSchema)
            && (SAVED_SCOPED_CORRECTIONS_SCHEMA.equals(parentSchema) || SCOPED_LIVE_REVIEW_SCHEMA.equals(parentSchema) || SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA.equals(parentSchema))
        || "ontology-refinement-plan-v24".equals(planSchema)
            && Set.of(SAVED_SCOPED_CORRECTIONS_SCHEMA, SCOPED_LIVE_REVIEW_SCHEMA, SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA, SCOPED_LIVE_CITATION_REPLACEMENT_SCHEMA).contains(parentSchema)
        || OntologyCitationLifecycleContract.LIVE_PLAN.equals(planSchema)
            && Set.of(SAVED_SCOPED_CORRECTIONS_SCHEMA, SCOPED_LIVE_REVIEW_SCHEMA, SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA,
                SCOPED_LIVE_CITATION_REPLACEMENT_SCHEMA, OntologyCitationLifecycleContract.LIVE_CONFIGURATION)
                .contains(parentSchema);
  }

  /** Reopens the declared parent, handoff and same-snapshot source slices before freezing material. */
  private static LiveScopePreparation prepareLiveScope(Configuration configuration, OpenedStores stores,
      SeparatedBusinessPlan plan, ObjectNode frozenDeclaration, ObjectNode frozenProviderIdentity) throws IOException {
    if (!plan.scopedLive()) throw invalid();
    var file = SeparatedFileDeclaration.parse(object(plan.document(), "scopedLiveScope"));
    ObjectNode declaration = frozenDeclaration == null
        ? currentCorrectionObject(readCurrentCorrectionFile(file)) : frozenDeclaration.deepCopy();
    if (!file.sha256().equals(sha256(CANONICAL.encodeCanonical(declaration).copyToByteArray()))) throw invalid();
    validateScopedLiveScope(declaration);
    if (!(plan.scopedLiveV3() ? "ontology-scoped-live-scope-v3" : plan.scopedLiveV2() ? "ontology-scoped-live-scope-v2" : "ontology-scoped-live-scope-v1")
        .equals(text(declaration, "schemaVersion"))) throw invalid();
    AnalysisRunId baseRun = plan.baseViewCheckpoint().address().runId();
    var base = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), baseRun);
    AnalysisRunOutput baseOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), baseRun)
        .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (base.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || baseOutput.ontologyOutput() == null || !plan.baseViewCheckpoint().equals(baseOutput.ontologyOutput().catalogCheckpoint())
        || !base.request().selectedSourceBasis().equals(baseOutput.selectedSourceBasis())
        || base.request().selectedSourceBasis().kind() != SelectedSourceBasis.Kind.PREPARED_V1) throw invalid();
    FrozenConfiguration baseFrozen = reopenFrozen(configuration, base.request().ontologyInputs().modelExecutionConfigurationRef());
    if (!liveParentVersionAllowed(text(plan.document(), "schemaVersion"), text(baseFrozen.document(), "schemaVersion"))) throw invalid();
    ObjectNode basePlan = object(object(baseFrozen.document(), "refinementExecution"), "plan");
    if (!sameCanonical(object(basePlan, "semanticHandoffCheckpoint"),
        OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))) throw invalid();
    var currentReader = configuredArtifactReader(configuration, stores, baseRun, BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
    if (!(currentReader instanceof OntologyArtifactReader baseReader)) throw invalid();
    AnalysisRunId handoffRun = plan.semanticHandoffCheckpoint().address().runId();
    var handoffOwner = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), handoffRun);
    var handoffFrozen = reopenFrozen(configuration, handoffOwner.request().ontologyInputs().modelExecutionConfigurationRef());
    var handoffReader = new OntologyArtifactReader(stores.withOutputRegistry(frozenOutputRegistry(handoffFrozen)).outputModules(), stores.evidenceSteps());
    ArrayNode refs = JsonNodeFactory.instance.arrayNode(), correctionRefs = JsonNodeFactory.instance.arrayNode();
    Set<String> unique = new LinkedHashSet<>(), corrections = new LinkedHashSet<>();
    for (JsonNode group : array(declaration, "scopes")) {
      for (JsonNode ref : group.path("recordRefs")) if (unique.add(ref.asText())) refs.add(ref.asText());
      JsonNode correction = group.path("correctionRecordRef");
      if (correction.isTextual() && corrections.add(correction.asText())) correctionRefs.add(correction.asText());
      for (JsonNode change : group.path("allowedChanges"))
        if (liveEditableChange((ObjectNode) change, plan.scopedLiveV2())
            && corrections.add(change.path("recordRef").asText())) correctionRefs.add(change.path("recordRef").asText());
    }
    var selection = OntologyArtifactReader.openLiveSecondLayerScope(baseReader, handoffReader, baseRun,
        baseOutput, plan.semanticHandoffCheckpoint(), text(plan.document(), "expectedBaseCatalogSha256"), refs, correctionRefs,
        plan.scopedLiveV2() ? array(declaration, "scopes") : null, plan.scopedLiveV3() ? declaration : null);
    Set<String> paths = new LinkedHashSet<>();
    for (JsonNode unit : array(declaration, "sourceUnits")) paths.add(unit.path("relativePath").asText());
    var texts = refinementSourceReader(stores).reopen(new VerifiedSourceInventoryReference(
        base.request().selectedSourceBasis().preparedSource().publication()), List.copyOf(paths));
    ObjectNode sources = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementSourceMenu
        .compileAtomicUnits(texts, array(declaration, "sourceUnits"));
    ObjectNode provider = frozenProviderIdentity == null ? providerExecutionIdentity(configuration, true, true).identity()
        : frozenProviderIdentity.deepCopy();
    ObjectNode runtime = object(provider, "runtimeIdentity");
    if (!"gpt-5.6-luna".equals(text(runtime, "model")) || !"low".equals(text(runtime, "reasoningEffort"))
        || !"fast".equals(text(provider, "serviceTier"))) throw invalid();
    return new LiveScopePreparation(declaration, selection.selection(), sources, provider, selection.replacementWitnesses());
  }

  /** Finds the already initialized first-layer cohort through frozen configuration ancestry. */
  private static OntologyUseExecutionContext.ScopedReadingBudgetProof liveBudgetProof(
      Configuration configuration, ArtifactReference sourceConfig, SelectedSourceBasis basis,
      AnalysisRunId baseRun, ObjectNode limit) throws IOException {
    Set<String> visited = new LinkedHashSet<>(); ArtifactReference ref = sourceConfig;
    for (int depth = 0; depth < 128; depth++) {
      if (!visited.add(ref.sha256().value())) throw invalid();
      FrozenConfiguration frozen = reopenFrozen(configuration, ref);
      if (frozen.document().path("orchestration").path("budget").isObject()) {
        var cap = new OntologyRefinementInput.Budget("scoped-live", positiveInt(limit, "maxNewStarts"),
            positiveInt(limit, "maxConcurrency"), 0);
        return scopedRefinementBudgetProof(configuration, frozen.document(), basis, baseRun, cap);
      }
      JsonNode savedScope = frozen.document().path("refinementExecution").path("verifiedScope");
      if (savedScope.isObject() && savedScope.path("completeGeneratedEntryIds").isArray()
          && savedScope.path("cohortId").isTextual()) {
        if (!sourceBasisNode(basis).equals(object(frozen.document(), "sourceBasis"))) throw invalid();
        ObjectNode budget = (ObjectNode) savedScope;
        var cap = new OntologyRefinementInput.Budget("scoped-live", positiveInt(limit, "maxNewStarts"),
            positiveInt(limit, "maxConcurrency"), 0);
        return scopedRefinementBudgetProof(configuration, budget,
            strictSortedStrings(array(budget, "completeGeneratedEntryIds")),
            text(object(object(frozen.document(), "normalizedConfig"), "paths"), "journalDirectory"),
            basis, baseRun, cap);
      }
      ObjectNode prior = object(object(frozen.document(), "refinementExecution"), "budgetSourceConfigurationRef");
      requireFields(prior, Set.of("artifactId", "sha256"));
      ref = new ArtifactReference(ArtifactId.parse(text(prior, "artifactId")), Sha256Digest.parse(text(prior, "sha256")));
    }
    throw invalid();
  }

  /** Builds model packets solely from the Reader selection and verified source-menu projection. */
  private static ArrayNode liveReadGoals(ObjectNode declaration, ObjectNode selection,
      ObjectNode sourceProjection, ObjectNode providerIdentity, String snapshotId) {
    Map<String, ObjectNode> records = new LinkedHashMap<>(), sources = new LinkedHashMap<>();
    for (JsonNode value : array(selection, "records")) {
      if (!(value instanceof ObjectNode row) || records.putIfAbsent(text(row, "recordRef"), row) != null) throw invalid();
    }
    for (JsonNode value : array(sourceProjection, "sourceUnits")) {
      if (!(value instanceof ObjectNode row) || sources.putIfAbsent(text(row, "ref"), row) != null) throw invalid();
    }
    ObjectNode origins = object(selection, "origins"), runtime = object(providerIdentity, "runtimeIdentity");
    ObjectNode model = JsonNodeFactory.instance.objectNode().put("model", text(runtime, "model"))
        .put("reasoningEffort", text(runtime, "reasoningEffort")).put("serviceTier", "fast").put("fastMode", true);
    boolean liveV3 = "ontology-scoped-live-scope-v3".equals(declaration.path("schemaVersion").asText());
    boolean liveV2 = liveV3 || "ontology-scoped-live-scope-v2".equals(declaration.path("schemaVersion").asText());
    ArrayNode goals = JsonNodeFactory.instance.arrayNode();
    for (JsonNode node : array(declaration, "scopes")) {
      ObjectNode group = (ObjectNode) node; String scopeRef = text(group, "scopeRef");
      ObjectNode goal = goals.addObject().put("scopeRef", scopeRef).put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
      ObjectNode input = goal.putObject("input").put("schemaVersion", liveV2 ? "ontology-scoped-relation-material-v3" : "ontology-scoped-relation-material-v2")
          .put("taskRef", "pending").put("scopeRef", scopeRef).put("sourceBasis", snapshotId);
      ArrayNode selected = input.putArray("records"), accepted = input.putArray("acceptedRecords");
      Set<String> taskRefs = new java.util.TreeSet<>(); ObjectNode originKinds = JsonNodeFactory.instance.objectNode();
      ArrayNode goalRefs = selection.path("scopeClosures").isObject()
          ? array(object(object(selection, "scopeClosures"), scopeRef), "recordRefs") : array(group, "recordRefs");
      for (JsonNode refNode : goalRefs) {
        String ref = refNode.asText(); ObjectNode row = records.get(ref); if (row == null) throw invalid();
        selected.add(row.deepCopy()); JsonNode origin = origins.path(ref);
        if (origin.path("rawOriginAuthenticated").asBoolean(false)) {
          taskRefs.add(text(object((ObjectNode) origin, "provenance"), "buildTask"));
          originKinds.put(ref, "SEALED_LEGACY_BUILD");
        } else { taskRefs.add(ref); originKinds.put(ref, "CURRENT_ONLY"); }
        if ("HISTORICAL_SOURCE_ELIGIBLE".equals(origin.path("originStatus").asText())) {
          ObjectNode item = accepted.addObject().put("itemRef", "current-definition:" + ref)
              .put("recordRef", ref).put("category", text(row, "category")).put("originStatus", "CURRENT_VIEW");
          item.set("value", object(row, "value").deepCopy());
        }
      }
      if (taskRefs.isEmpty()) throw invalid();
      Set<String> groupRecords = liveTextSet(goalRefs), included = new LinkedHashSet<>();
      JsonNode prior = selection.path("acceptedRecords"); Map<String, ObjectNode> parents = new LinkedHashMap<>();
      if (prior.isArray()) for (JsonNode value : prior) {
        if (!(value instanceof ObjectNode item)) throw invalid();
        if (!item.path("ownerRelationRef").isTextual() && item.path("fromRef").isTextual() && item.path("toRef").isTextual()
            && parents.putIfAbsent(text(item, "itemRef"), item) != null) throw invalid();
      }
      if (prior.isArray()) for (JsonNode value : prior) {
        ObjectNode item = (ObjectNode) value; String owner = item.path("ownerRelationRef").asText("");
        ObjectNode relevance = item;
        if (!owner.isBlank()) {
          relevance = parents.get(owner); if (relevance == null) continue;
          if (!item.path("fromRef").equals(relevance.path("fromRef")) || !item.path("toRef").equals(relevance.path("toRef"))) throw invalid();
        }
        if (groupRecords.contains(relevance.path("fromRef").asText()) || groupRecords.contains(relevance.path("toRef").asText())) {
          if (!included.add(text(item, "itemRef"))) throw invalid(); accepted.add(item.deepCopy());
        }
      }
      input.set("questions", array(group, "questions").deepCopy());
      input.set("allowedChanges", array(group, "allowedChanges").deepCopy());
      Set<String> selectedSources = liveTextSet(array(group, "sourceRefs"));
      ArrayNode bodies = input.putArray("sourceUnits"), code = input.putArray("codeUnits");
      for (String ref : selectedSources) {
        ObjectNode source = sources.get(ref); if (source == null) throw invalid();
        bodies.addObject().put("sourceRef", ref).put("text", text(source, "text"));
      }
      for (JsonNode value : array(sourceProjection, "codeUnits")) {
        if (!(value instanceof ObjectNode unit)) throw invalid();
        if (!selectedSources.contains(text(unit, "sourceRef"))) continue;
        ObjectNode row = code.addObject().put("unitRef", text(unit, "unitRef")).put("sourceRef", text(unit, "sourceRef"));
        row.set("startLine", unit.path("startLine").deepCopy()); row.set("endLine", unit.path("endLine").deepCopy());
      }
      if (code.isEmpty()) throw invalid();
      ArrayNode menu = input.putArray("sourceMenu"); ObjectNode map = goal.putObject("sourceMap");
      map.set("originKinds", originKinds); ObjectNode supplements = map.putObject("supplementUnits");
      if (liveV3) map.putArray("supplementAuthorization");
      if (group.has("supplementSources")) for (JsonNode value : array(group, "supplementSources")) {
        ObjectNode entry = (ObjectNode) value; String ref = text(entry, "sourceRef");
        ObjectNode source = sources.get(ref); if (source == null) throw invalid();
        menu.add(entry.deepCopy()); ObjectNode unit = supplements.putObject(ref);
        unit.set("questionRefs", array(entry, "questionRefs").deepCopy());
        unit.set("operationRefs", array(entry, "operationRefs").deepCopy());
        unit.putArray("sourceUnits").addObject().put("sourceRef", ref).put("text", text(source, "text"));
        ArrayNode extraCode = unit.putArray("codeUnits");
        for (JsonNode value2 : array(sourceProjection, "codeUnits")) {
          ObjectNode physical = (ObjectNode) value2; if (!ref.equals(text(physical, "sourceRef"))) continue;
          ObjectNode item = extraCode.addObject().put("unitRef", text(physical, "unitRef")).put("sourceRef", ref);
          item.set("startLine", physical.path("startLine").deepCopy()); item.set("endLine", physical.path("endLine").deepCopy());
        }
        if (extraCode.isEmpty()) throw invalid();
      }
      ObjectNode task = map.putObject("scopedReadingTask")
          .put("taskKey", "pending").put("stage", "READ").put("scopeRef", scopeRef).put("protocolVersion", liveV2 ? "scoped-live-v2" : "scoped-live-v1");
      ArrayNode taskScope = task.putArray("scopeTaskRefs"); taskRefs.forEach(taskScope::add); task.set("modelConfiguration", model.deepCopy());
    }
    return goals;
  }

  private static ObjectNode liveMaterialDigests(ArrayNode goals) {
    if (goals.isEmpty()) throw invalid();
    String root = "scoped-live-v2".equals(goals.get(0).at("/sourceMap/scopedReadingTask/protocolVersion").asText())
        ? "/prompts/evidence-ontology/scoped-live-v2/" : "/prompts/evidence-ontology/scoped-live-v1/";
    ObjectNode result = JsonNodeFactory.instance.objectNode().put("promptBundleSha256", resourceDigest(
        List.of(root + "common.zh.txt", root + "read.zh.txt", root + "correct.zh.txt", root + "check.zh.txt", root + "output.zh.txt")).value());
    ArrayNode requests = result.putArray("initialRequests");
    for (JsonNode value : goals) {
      if (!(value instanceof ObjectNode goal)) throw invalid();
      ObjectNode input = object(goal, "input"), sourceMap = object(goal, "sourceMap");
      String stage = text(goal, "initialStage"); if ("BLOCKED".equals(stage)) continue;
      var prepared = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.prepareScopedLive(stage, input, sourceMap);
      var request = prepared.request();
      requests.addObject().put("scopeRef", text(goal, "scopeRef"))
          .put("inputSha256", sha256(request.untrustedInputJson().copyToByteArray()))
          .put("schemaSha256", sha256(request.outputJsonSchema().copyToByteArray()))
          .put("instructionsSha256", sha256(request.systemInstructions().getBytes(StandardCharsets.UTF_8)))
          .put("sourceMapSha256", sha256(CANONICAL.encodeCanonical(sourceMap).copyToByteArray()));
    }
    return result;
  }

  /** Uses only the already reauthenticated parent v29 saved-repair evidence as a count anchor. */
  private static ObjectNode liveTrustedExternalReceipt(ObjectNode parentFrozen,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof) {
    JsonNode pairs = parentFrozen.at("/refinementExecution/scopedRelationInput/savedRepairPairs");
    if (!pairs.isArray() || pairs.isEmpty()) throw invalid();
    int external = -1, latestReserved = -1; ArrayNode receiptHashes = JsonNodeFactory.instance.arrayNode();
    for (JsonNode pair : pairs) {
      JsonNode row = pair.path("history").path("reviewFinish");
      if (!(row instanceof ObjectNode transport)) throw invalid();
      byte[] bytes;
      try { bytes = Base64.getDecoder().decode(text(transport, "originalUtf8Base64")); }
      catch (IllegalArgumentException malformed) { throw invalid(); }
      String digest = sha256(bytes); if (!digest.equals(text(transport, "originalSha256"))) throw invalid();
      ObjectNode finish = currentCorrectionObject(ImmutableBytes.copyOf(bytes));
      if (!"object-boundary-budget-bridge-receipt-v1".equals(text(finish, "schemaVersion"))
          || !proof.cohortId().equals(text(finish, "cohortId"))) throw invalid();
      JsonNode count = finish.path("externalPhysicalStarts"), remaining = finish.path("conservativeRemaining");
      ObjectNode after = object(finish, "after"); JsonNode reserved = after.path("reservedStarts");
      if (!count.isIntegralNumber() || !count.canConvertToInt() || count.intValue() < 0
          || !reserved.isIntegralNumber() || !reserved.canConvertToInt() || reserved.intValue() < 0
          || !remaining.isIntegralNumber() || !remaining.canConvertToInt()
          || after.path("maxStarts").asInt(-1) != proof.maxStarts()
          || remaining.intValue() != proof.maxStarts() - reserved.intValue() - count.intValue()
          || (external >= 0 && external != count.intValue())) throw invalid();
      external = count.intValue(); latestReserved = Math.max(latestReserved, reserved.intValue()); receiptHashes.add(digest);
    }
    ObjectNode result = JsonNodeFactory.instance.objectNode().put("externalPhysicalStarts", external)
        .put("minimumReservedStarts", latestReserved).put("cohortId", proof.cohortId());
    result.set("receiptSha256s", receiptHashes); return result;
  }

  private static int liveTrustedExternalStarts(ObjectNode parentFrozen,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof) {
    return liveTrustedExternalReceipt(parentFrozen, proof).path("externalPhysicalStarts").asInt(-1);
  }

  private static ObjectNode liveTrustedExternalReceiptFromAncestry(Configuration configuration, ArtifactReference reference,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof) throws IOException {
    Set<String> visited = new LinkedHashSet<>(); ArtifactReference current = reference;
    for (int depth = 0; depth < 128; depth++) {
      if (!visited.add(current.sha256().value())) throw invalid();
      FrozenConfiguration frozen = reopenFrozen(configuration, current);
      if (frozen.kind() == FrozenConfigurationKind.SAVED_SCOPED_CORRECTIONS) return liveTrustedExternalReceipt(frozen.document(), proof);
      if (frozen.kind() != FrozenConfigurationKind.SCOPED_LIVE_REVIEW && frozen.kind() != FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW && frozen.kind() != FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT) throw invalid();
      ObjectNode saved = object(object(frozen.document(), "refinementExecution"), "livePreparation");
      if (!proof.cohortId().equals(text(object(saved, "sharedBudget"), "cohortId"))
          || !proof.sourceBasisSha256().equals(text(object(saved, "sharedBudget"), "sourceBasisSha256"))) throw invalid();
      ObjectNode prior = object(object(frozen.document(), "refinementExecution"), "budgetSourceConfigurationRef");
      requireFields(prior, Set.of("artifactId", "sha256"));
      current = new ArtifactReference(ArtifactId.parse(text(prior, "artifactId")), Sha256Digest.parse(text(prior, "sha256")));
    }
    throw invalid();
  }

  private static int liveValidationRemaining(int previousAttempts, int requestedStarts) {
    if (previousAttempts < 0 || previousAttempts > 10 || requestedStarts < 1
        || requestedStarts > 10 - previousAttempts) throw invalid();
    return 10 - previousAttempts;
  }

  private static int liveValidationAncestorStarts(PrivateModelJobResultStore journal, AnalysisRunId runId,
      ArrayNode goals, ObjectNode report) {
    org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal, runId, goals, report);
    JsonNode count = report.path("startAttempts");
    if (!count.isIntegralNumber() || !count.canConvertToInt() || count.intValue() < 0 || count.intValue() > 10) throw invalid();
    return count.intValue();
  }

  /** Reopens every published live predecessor and conservatively counts its native start markers. */
  private static ObjectNode liveValidationBudget(Configuration configuration, OpenedStores stores,
      PersistedAnalysisRunRequest base, int requestedStarts) throws IOException {
    PersistedAnalysisRunRequest cursor = base; Set<String> visited = new LinkedHashSet<>();
    ArrayNode ancestors = JsonNodeFactory.instance.arrayNode(); int attempts = 0;
    for (int depth = 0; depth < 128; depth++) {
      AnalysisRunId runId = cursor.analysisRun().runId();
      if (!visited.add(runId.value())) throw invalid();
      FrozenConfiguration frozen = reopenFrozen(configuration, cursor.request().ontologyInputs().modelExecutionConfigurationRef());
      if (frozen.kind() == FrozenConfigurationKind.SAVED_SCOPED_CORRECTIONS) {
        ObjectNode result = JsonNodeFactory.instance.objectNode().put("maxStarts", 10)
            .put("previousStartAttempts", attempts).put("remainingStarts", liveValidationRemaining(attempts, requestedStarts));
        result.set("ancestors", ancestors); return result;
      }
      if ((frozen.kind() != FrozenConfigurationKind.SCOPED_LIVE_REVIEW && frozen.kind() != FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW && frozen.kind() != FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT)
          || cursor.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
          || RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), runId).isEmpty()) throw invalid();
      ObjectNode execution = object(frozen.document(), "refinementExecution");
      SeparatedBusinessPlan prior = SeparatedBusinessPlan.parse(null, CANONICAL.encodeCanonical(object(execution, "plan")).copyToByteArray());
      if (!prior.scopedLive() || !prior.sha256().equals(text(execution, "planSha256"))) throw invalid();
      var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), runId, "ontology-refinement");
      ObjectNode report = journal.readActivityReadingPlan("scoped-live-execution").orElseThrow(OntologyConfiguredRuntime::invalid);
      int count = liveValidationAncestorStarts(journal, runId, array(object(execution, "livePreparation"), "goals"), report);
      if (count > 10 - attempts) throw invalid();
      attempts += count; ancestors.addObject().put("runId", runId.value()).put("planSha256", prior.sha256()).put("startAttempts", count);
      cursor = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), prior.baseViewCheckpoint().address().runId());
    }
    throw invalid();
  }

  private record LiveHistory(ObjectNode config, ObjectNode manifest, ObjectNode receipt) {}

  /** Reopens and counts the finite registered legacy budget without selecting a business target. */
  private static LiveHistory liveHistoricalBudget(ObjectNode scope, OntologyUseExecutionContext.ScopedReadingBudgetProof proof) throws IOException {
    ObjectNode history = object(scope, "historicalAccounting");
    var configFile = SeparatedFileDeclaration.parse(object(history, "configuration"));
    var manifestFile = SeparatedFileDeclaration.parse(object(history, "sourceManifest"));
    ObjectNode config = currentCorrectionObject(readCurrentCorrectionFile(configFile));
    ObjectNode manifest = currentCorrectionObject(readCurrentCorrectionFile(manifestFile));
    requireFields(config, Set.of("schemaVersion", "journalRoot", "privateAccountingRunId", "privateAccountingRunIsNotFormalPublication",
        "phase", "cohortId", "sourceBasisSha256", "entryIds", "maxStarts", "maxConcurrency", "externalPhysicalStarts", "externalLedgers", "targets"));
    if (!"object-boundary-budget-config-v1".equals(text(config, "schemaVersion"))
        || !"generic-refinement-frozen-inputs-v1".equals(text(manifest, "schemaVersion"))
        || !Set.of("ontology-refinement", "ontology-object-boundary").contains(text(config, "phase"))
        || !config.path("privateAccountingRunIsNotFormalPublication").isBoolean()
        || !config.path("privateAccountingRunIsNotFormalPublication").asBoolean()
        || !Path.of(text(config, "journalRoot")).toRealPath().equals(proof.journalDirectory().toRealPath())
        || !proof.cohortId().equals(text(config, "cohortId"))
        || !proof.sourceBasisSha256().equals(text(config, "sourceBasisSha256"))
        || proof.maxStarts() != positiveInt(config, "maxStarts")
        || proof.cohortMaxConcurrency() != positiveInt(config, "maxConcurrency")
        || !proof.completeGeneratedEntryIds().equals(strictSortedStrings(array(config, "entryIds")))) throw invalid();
    AnalysisRunId.parse(text(config, "privateAccountingRunId"));
    int total = 0; Set<String> paths = new LinkedHashSet<>(); ArrayNode ledgerHashes = JsonNodeFactory.instance.arrayNode();
    List<ObjectNode> ledgers = new ArrayList<>();
    for (JsonNode value : array(config, "externalLedgers")) {
      if (!(value instanceof ObjectNode ledger)) throw invalid();
      requireFields(ledger, Set.of("path", "sha256", "physicalStarts"));
      Path declared = Path.of(text(ledger, "path"));
      if (!declared.isAbsolute() || Files.isSymbolicLink(declared)) throw invalid();
      Path real = realRegularFile(declared, false); if (!paths.add(real.toString())) throw invalid();
      byte[] bytes = readBytes(real); String digest = sha256(bytes);
      if (!digest.equals(text(ledger, "sha256"))) throw invalid();
      ObjectNode saved = currentCorrectionObject(ImmutableBytes.copyOf(bytes));
      JsonNode count = ledger.path("physicalStarts");
      if (!count.isIntegralNumber() || !count.canConvertToInt() || count.intValue() < 0
          || !saved.path("calls").isArray() || saved.path("calls").size() != count.intValue()) throw invalid();
      total = Math.addExact(total, count.intValue()); ledgerHashes.add(digest); ledgers.add(saved);
    }
    liveVerifyLegacyLedgerScopes(manifest, ledgers);
    JsonNode declaredTotal = config.path("externalPhysicalStarts");
    if (!declaredTotal.isIntegralNumber() || !declaredTotal.canConvertToInt() || declaredTotal.intValue() != total) throw invalid();
    ObjectNode receipt = JsonNodeFactory.instance.objectNode().put("configurationSha256", configFile.sha256())
        .put("sourceManifestSha256", manifestFile.sha256()).put("externalPhysicalStarts", total).put("cohortId", proof.cohortId())
        .put("historicalPhase", text(config, "phase"));
    receipt.set("ledgerSha256s", ledgerHashes); return new LiveHistory(config, manifest, receipt);
  }

  /** Maps only the finite known legacy ledger adapters to registered suite IDs. */
  private static void liveVerifyLegacyLedgerScopes(ObjectNode manifest, List<ObjectNode> ledgers) {
    Set<String> suites = new LinkedHashSet<>();
    for (JsonNode value : array(manifest, "suites")) {
      if (!(value instanceof ObjectNode suite) || !suites.add(text(suite, "id"))) throw invalid();
      for (JsonNode call : array(suite, "calls")) if (!call.isTextual() || call.asText().isBlank()) throw invalid();
    }
    if (suites.isEmpty()) throw invalid();
    Set<String> scopeSchemas = Set.of("generic-thin-call-ledger-v1", "targeted-increment-call-ledger-v1", "authoritative-path-call-ledger-v1");
    Set<String> scopeKeySchemas = Set.of("range-reading-call-ledger-v1", "unit-reading-call-ledger-v1", "authority-delta-call-ledger-v1", "bound-financial-call-ledger-v1");
    Map<String, String> authoritative = new LinkedHashMap<>();
    for (ObjectNode ledger : ledgers) {
      String schema = text(ledger, "schemaVersion");
      if (!scopeSchemas.contains(schema) && !scopeKeySchemas.contains(schema) && !"authoritative-path-local-recovery-v1".equals(schema)) throw invalid();
      if ("authoritative-path-local-recovery-v1".equals(schema)) continue;
      for (JsonNode value : array(ledger, "calls")) {
        if (!(value instanceof ObjectNode call)) throw invalid();
        String scope = text(call, scopeSchemas.contains(schema) ? "scope" : "scopeKey");
        if (!suites.contains(scope)) throw invalid();
        if ("authoritative-path-call-ledger-v1".equals(schema)) {
          String key = liveLegacyCallKey(call);
          if (authoritative.putIfAbsent(key, scope) != null) throw invalid();
        }
      }
    }
    for (ObjectNode ledger : ledgers) if ("authoritative-path-local-recovery-v1".equals(text(ledger, "schemaVersion")))
      for (JsonNode value : array(ledger, "calls")) {
        if (!(value instanceof ObjectNode call) || !authoritative.containsKey(liveLegacyCallKey(call))) throw invalid();
      }
  }

  private static String liveLegacyCallKey(ObjectNode call) {
    ArrayNode fields = JsonNodeFactory.instance.arrayNode().add(text(call, "taskId"))
        .add(text(call, "stableTarget")).add(text(call, "requestSha256"));
    requireHash(text(call, "requestSha256")); return sha256(CANONICAL.encodeCanonical(fields).copyToByteArray());
  }

  /** Authenticates finite legacy target/task disjointness for one exact original claim. */
  private static ObjectNode liveHistoricalAccounting(ObjectNode scope,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof, ObjectNode origin, String stableIdentity) throws IOException {
    return liveHistoricalAccountingChecked(scope, proof, origin, stableIdentity, false);
  }

  private static ObjectNode liveHistoricalAccountingForTypedRecords(ObjectNode scope,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof, ObjectNode origin, String stableIdentity) throws IOException {
    return liveHistoricalAccountingChecked(scope, proof, origin, stableIdentity, true);
  }

  private static ObjectNode liveHistoricalAccountingChecked(ObjectNode scope,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof, ObjectNode origin, String stableIdentity, boolean extended) throws IOException {
    LiveHistory history = liveHistoricalBudget(scope, proof); ObjectNode config = history.config(), manifest = history.manifest();
    requireHash(stableIdentity); String task = text(object(origin, "provenance"), "buildTask");
    String originKind = text(origin, "kind");
    if (!"properties".equals(originKind) && !(extended && Set.of("objects", "rules", "measures", "metrics", "dimensions").contains(originKind))) throw invalid();
    ObjectNode targets = object(config, "targets");
    var targetValues = targets.elements();
    while (targetValues.hasNext()) {
      JsonNode node = targetValues.next(); if (!(node instanceof ObjectNode target)) throw invalid();
      requireFields(target, Set.of("stableIdentity", "identityDescriptor", "historicalStartsInNativeRecordLedger", "remainingAtPreflight", "priorPurpose", "identityPolicy"));
      ObjectNode descriptor = object(target, "identityDescriptor");
      requireFields(descriptor, Set.of("domain", "sourceBasisSha256", "fieldFamily", "objectRefs"));
      text(descriptor, "domain"); text(target, "priorPurpose"); text(target, "identityPolicy");
      if (!proof.sourceBasisSha256().equals(text(descriptor, "sourceBasisSha256"))
          || !"OBJECT_BOUNDARY".equals(text(descriptor, "fieldFamily"))
          || liveTextSet(array(descriptor, "objectRefs")).isEmpty()
          || !sha256(CANONICAL.encodeCanonical(descriptor).copyToByteArray()).equals(text(target, "stableIdentity"))
          || stableIdentity.equals(text(target, "stableIdentity"))) throw invalid();
      if (extended && "objects".equals(originKind)) {
        Set<String> registered = liveTextSet(array(descriptor, "objectRefs"));
        String id = text(origin, "id");
        if (registered.contains(id) || (origin.path("provenance").path("originalKey").isTextual()
            && registered.contains(origin.path("provenance").path("originalKey").asText()))) throw invalid();
      }
      for (String field : List.of("historicalStartsInNativeRecordLedger", "remainingAtPreflight")) {
        JsonNode n = target.path(field); if (!n.isIntegralNumber() || !n.canConvertToInt() || n.intValue() < 0 || n.intValue() > 3) throw invalid();
      }
    }
    for (JsonNode suite : array(manifest, "suites")) {
      if (!(suite instanceof ObjectNode row)) throw invalid(); text(row, "id");
      for (JsonNode call : array(row, "calls")) if (!call.isTextual() || call.asText().isBlank() || task.equals(call.asText())) throw invalid();
    }
    array(manifest, "sourceFiles"); array(manifest, "excludedFromGeneration");
    ObjectNode receipt = history.receipt().deepCopy().put("originalTaskRef", task).put("stableIdentity", stableIdentity);
    return receipt;
  }

  private static String liveOriginalIdentity(ObjectNode origin, String sourceBasisKey) {
    ObjectNode raw = object(origin, "originalRawRecord"), provenance = object(origin, "provenance");
    if (!"HISTORICAL_SOURCE_ELIGIBLE".equals(text(origin, "originStatus"))
        || !origin.path("rawOriginAuthenticated").asBoolean(false)
        || !"SEALED_LEGACY_THIN_MODEL_RAW".equals(text(origin, "originalRawFormat"))
        || !text(provenance, "originalKey").equals(text(raw, "key"))
        || !text(provenance, "originalKey").equals(text(origin, "originalKey"))
        || !sha256(CANONICAL.encodeCanonical(raw).copyToByteArray()).equals(text(origin, "originalRecordSha256"))) throw invalid();
    String pointer = text(provenance, "recordPointer"); if (!pointer.startsWith("/")) throw invalid();
    return org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.scopedOriginalIdentity(
        sourceBasisKey, text(provenance, "buildTask"), text(origin, "kind"), pointer, raw);
  }

  /** A READ that can write consumes the same stable correction attempt as a later CORRECT. */
  private static ObjectNode liveWriteReadGoal(ObjectNode goal, ObjectNode origin, String sourceBasisKey, int nextRound) {
    if (nextRound < 1 || nextRound > 3) throw invalid();
    String ref = text(origin, "id"); boolean selected = false;
    for (JsonNode row : array(object(goal, "input"), "records")) if (ref.equals(row.path("recordRef").asText())) selected = true;
    if (!selected) throw invalid();
    return goal.deepCopy().put("initialStage", "READ")
        .put("stableIdentity", liveOriginalIdentity(origin, sourceBasisKey)).put("nextRound", nextRound);
  }

  /** Prepares a correction from the verified original claim and prior review, never an expected after-value. */
  private static ObjectNode liveCorrectionGoal(ObjectNode goal, ObjectNode origin, String sourceBasisKey, int nextRound) {
    String ref = text(origin, "id"); ObjectNode raw = object(origin, "originalRawRecord"), facet = object(origin, "facet"), provenance = object(origin, "provenance");
    String stable = liveOriginalIdentity(origin, sourceBasisKey);
    if (!ref.equals(text(facet, "recordRef")) || !"VERIFIED".equals(text(facet, "status"))
        || !facet.path("confirmedError").isBoolean() || !facet.path("confirmedError").asBoolean()
        || !"REJECTED".equals(text(facet, "originalAssessment")) || nextRound < 1 || nextRound > 3) throw invalid();
    String pointer = text(provenance, "recordPointer");
    ObjectNode result = goal.deepCopy().put("initialStage", "CORRECT").put("stableIdentity", stable).put("nextRound", nextRound);
    ObjectNode input = object(result, "input"); input.put("schemaVersion", "scoped-live-v2".equals(
        result.at("/sourceMap/scopedReadingTask/protocolVersion").asText()) ? "scoped-atomic-correction-material-v3" : "scoped-atomic-correction-material-v2");
    input.set("priorProposal", raw.deepCopy());
    input.putArray("errors").addObject().put("recordRef", ref).put("rootCause", text(facet, "rootCause"))
        .put("problem", text(facet, "explanation")).put("originalPointer", pointer);
    ArrayNode locked = input.putArray("lockedRecordRefs"); boolean selected = false;
    for (JsonNode row : array(input, "records")) {
      String item = row.path("recordRef").asText(); if (ref.equals(item)) selected = true; else locked.add(item);
    }
    if (!selected) throw invalid();
    object(object(result, "sourceMap"), "scopedReadingTask").put("stage", "CORRECT"); return result;
  }

  private static int livePriorCorrectionAttempts(Configuration configuration, PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding binding, String stableIdentity, ObjectNode origin,
      String receiptSha256) {
    ObjectNode snapshot = store.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    int used = snapshot.path("usedAttempts").asInt(-1); if (used < 0 || used > 3) throw invalid();
    ObjectNode provenance = object(origin, "provenance");
    if (used > 0) store.verifyOntologyNativeRecordCorrectionAnchor(binding.sourceBasisSha256(), text(provenance, "buildTask"),
        text(origin, "kind"), text(provenance, "recordPointer"), receiptSha256, stableIdentity);
    for (int round = 1; round <= used; round++) {
      ObjectNode prior = store.ontologyRefinementRecordAttemptOrigin(stableIdentity, round, 3).orElseThrow(OntologyConfiguredRuntime::invalid);
      AnalysisRunId run = AnalysisRunId.parse(text(prior, "runId")); String task = text(prior, "taskKey"), fingerprint = text(prior, "inputFingerprint");
      var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), run, "ontology-refinement");
      ObjectNode started = journal.readOntologyStarted(task).orElseThrow(OntologyConfiguredRuntime::invalid);
      ObjectNode outcome = journal.readOntologyOutcome(task).orElseThrow(OntologyConfiguredRuntime::invalid);
      JsonNode metadata = outcome.path("metadata"), marker = metadata.path("sourceMap").path("recordCorrection");
      if (!fingerprint.equals(started.path("inputFingerprint").asText()) || !fingerprint.equals(metadata.path("inputFingerprint").asText())
          || !stableIdentity.equals(marker.path("stableIdentity").asText()) || marker.path("round").asInt(-1) != round
          || !metadata.path("requestStarted").asBoolean(false) || !metadata.path("requestEnded").asBoolean(false)) throw invalid();
      var raw = journal.readOntologyRaw(task).orElseThrow(OntologyConfiguredRuntime::invalid);
      if (!raw.status().name().equals(metadata.path("rawCaptureStatus").asText())
          || raw.actualBytes() != outcome.at("/rawResponse/actualBytes").asLong(-1)) throw invalid();
      store.verifyCompletedOntologyReadingRecordStart(binding, stableIdentity,
          store.ontologyReadingAttemptKey("ontology-refinement", task, fingerprint));
    }
    return used;
  }

  private static ObjectNode liveBudgetWire(OntologyUseExecutionContext.ScopedReadingBudgetProof proof) {
    ObjectNode value = JsonNodeFactory.instance.objectNode().put("cohortId", proof.cohortId())
        .put("sourceBasisSha256", proof.sourceBasisSha256()).put("maxStarts", proof.maxStarts())
        .put("maxConcurrency", proof.maxConcurrency()).put("cohortMaxConcurrency", proof.cohortMaxConcurrency())
        .put("quotaScope", proof.quotaScope());
    ArrayNode entries = value.putArray("completeGeneratedEntryIds"); proof.completeGeneratedEntryIds().forEach(entries::add);
    return value;
  }

  private static ObjectNode liveFrozenPreparation(Configuration configuration, OpenedStores stores,
      SeparatedBusinessPlan plan, PersistedAnalysisRunRequest base, ObjectNode frozenDeclaration,
      ObjectNode frozenProviderIdentity, ArrayNode frozenGoals) throws IOException {
    if (plan.scopedLiveV3()) {
      for (String[] contract : List.of(new String[]{"ADMISSION","admission"}, new String[]{"CATALOG","catalog"},
          new String[]{"COVERAGE","coverage"}, new String[]{"REFINEMENT","log"}, new String[]{"SOURCE_MAP","source-map"})) {
        var policy = stores.outputModules().resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + contract[0], "ontology-scoped-relation-" + contract[1] + "-v5"));
        boolean privateRows = "REFINEMENT".equals(contract[0]) || "SOURCE_MAP".equals(contract[0]);
        if (policy.publicContentExposure() != (privateRows
            ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
            : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8)) throw invalid();
      }
    }
    LiveScopePreparation prepared = prepareLiveScope(configuration, stores, plan, frozenDeclaration, frozenProviderIdentity);
    var proof = liveBudgetProof(configuration, base.request().ontologyInputs().modelExecutionConfigurationRef(),
        base.request().selectedSourceBasis(), base.analysisRun().runId(), object(plan.document(), "readingBudget"));
    ObjectNode origins = object(prepared.selection(), "origins");
    ArrayNode goals = liveReadGoals(prepared.declaration(), prepared.selection(), prepared.sourceProjection(),
        prepared.providerIdentity(), base.request().selectedSourceBasis().snapshotId().value());
    var historyStore = new PrivateModelJobResultStore(configuration.journalDirectory(), base.analysisRun().runId(), "ontology-refinement");
    var binding = historyStore.bindOntologyReadingBudget(proof.sourceBasisSha256(), proof.completeGeneratedEntryIds(),
        proof.maxStarts(), proof.cohortMaxConcurrency());
    if (!proof.cohortId().equals(binding.cohortId())) throw invalid();
    boolean fresh = frozenProviderIdentity != null;
    if (frozenGoals != null && frozenGoals.size() != goals.size()) throw invalid();
    LiveHistory budgetHistory = null; ObjectNode trustedBudget = null;
    try {
      FrozenConfiguration parentFrozen = reopenFrozen(configuration, base.request().ontologyInputs().modelExecutionConfigurationRef());
      trustedBudget = plan.scopedLiveV2() ? liveTrustedExternalReceiptFromAncestry(configuration,
          base.request().ontologyInputs().modelExecutionConfigurationRef(), proof)
          : liveTrustedExternalReceipt(parentFrozen.document(), proof);
      budgetHistory = liveHistoricalBudget(prepared.declaration(), proof);
      if (budgetHistory.receipt().path("externalPhysicalStarts").asInt(-1) != trustedBudget.path("externalPhysicalStarts").asInt(-2)) throw invalid();
      ObjectNode currentBudget = historyStore.ontologyReadingBudget(binding);
      if (currentBudget.path("reservedStarts").asInt(-1) < trustedBudget.path("minimumReservedStarts").asInt(-1)) throw invalid();
    } catch (IOException | IllegalArgumentException | IllegalStateException unavailable) {
      budgetHistory = null; trustedBudget = null; // No new start without the authenticated parent and historical accounting.
    }
    int externalStarts = budgetHistory == null ? -1 : budgetHistory.receipt().path("externalPhysicalStarts").asInt(-1);
    for (int i = 0; i < goals.size(); i++) {
      ObjectNode group = (ObjectNode) array(prepared.declaration(), "scopes").get(i), goal = (ObjectNode) goals.get(i);
      ObjectNode saved = frozenGoals == null ? null : (ObjectNode) frozenGoals.get(i);
      if (plan.scopedLiveV2() && !array(object(object(prepared.selection(), "scopeClosures"), text(group, "scopeRef")), "gaps").isEmpty()) {
        goal.put("initialStage", "BLOCKED").put("blockReason", "SEMANTIC_DEPENDENCY_UNRESOLVED"); continue;
      }
      if (budgetHistory == null) {
        goal.put("initialStage", "BLOCKED").put("blockReason", "BUDGET_HISTORY_AUTHENTICATION_REQUIRED"); continue;
      }
      if (saved != null && "BLOCKED".equals(saved.path("initialStage").asText())) {
        goal.put("initialStage", "BLOCKED").put("blockReason", text(saved, "blockReason")); continue;
      }
      String correction = group.path("correctionRecordRef").isNull() ? null : group.path("correctionRecordRef").asText();
      String editable = null;
      for (JsonNode change : group.path("allowedChanges"))
        if (liveEditableChange((ObjectNode) change, plan.scopedLiveV2())) editable = change.path("recordRef").asText();
      String target = correction != null ? correction : editable;
      if (target == null) continue;
      ObjectNode origin = object(origins, target);
      if (!origin.path("rawOriginAuthenticated").asBoolean(false)) {
        goal.put("initialStage", "BLOCKED").put("blockReason", "ORIGINAL_RAW_AUTHENTICATION_REQUIRED");
        continue;
      }
      try {
        ObjectNode first = correction != null ? liveCorrectionGoal(goal, origin, proof.sourceBasisSha256(), 1)
            : liveWriteReadGoal(goal, origin, proof.sourceBasisSha256(), 1);
        String stable = text(first, "stableIdentity");
        ObjectNode account = plan.scopedLiveV2() ? liveHistoricalAccountingForTypedRecords(prepared.declaration(), proof, origin, stable)
            : liveHistoricalAccounting(prepared.declaration(), proof, origin, stable);
        int historical = account.path("externalPhysicalStarts").asInt(-1);
        if (externalStarts >= 0 && externalStarts != historical) throw invalid(); externalStarts = historical;
        int used = fresh ? (saved == null ? -1 : saved.path("nextRound").asInt(-1) - 1)
            : livePriorCorrectionAttempts(configuration, historyStore, binding, stable, origin,
                plan.semanticHandoffCheckpoint().moduleReceiptSha256().value());
        if (used < 0 || used >= 3) { goal.put("initialStage", "BLOCKED").put("blockReason", "CORRECTION_ALLOWANCE_EXHAUSTED"); continue; }
        ObjectNode corrected = correction != null ? liveCorrectionGoal(goal, origin, proof.sourceBasisSha256(), used + 1)
            : liveWriteReadGoal(goal, origin, proof.sourceBasisSha256(), used + 1);
        corrected.set("historicalAccounting", account);
        ObjectNode anchor = corrected.putObject("originalAnchor").put("sourceBasisSha256", proof.sourceBasisSha256())
            .put("taskRef", text(object(origin, "provenance"), "buildTask")).put("category", text(origin, "kind"))
            .put("path", text(object(origin, "provenance"), "recordPointer"))
            .put("receiptSha256", plan.semanticHandoffCheckpoint().moduleReceiptSha256().value());
        anchor.put("stableIdentity", stable); goals.set(i, corrected);
      } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
        if (saved != null && !"BLOCKED".equals(saved.path("initialStage").asText())) throw new IllegalStateException("SCOPED_LIVE_HISTORY_DRIFT", failure);
        goal.put("initialStage", "BLOCKED").put("blockReason", "CORRECTION_HISTORY_UNVERIFIED");
      }
    }
    if (externalStarts < 0) {
      for (int i = 0; i < goals.size(); i++) {
        ObjectNode goal = (ObjectNode) goals.get(i);
        if (frozenGoals != null && !"BLOCKED".equals(frozenGoals.get(i).path("initialStage").asText())) throw invalid();
        if (!"BLOCKED".equals(goal.path("initialStage").asText()))
          goal.put("initialStage", "BLOCKED").put("blockReason", "BUDGET_HISTORY_UNVERIFIED");
      }
    }
    if (!fresh && externalStarts >= 0) {
      ObjectNode snapshot = historyStore.ontologyReadingBudget(binding);
      if (snapshot.path("inFlight").asInt(-1) != 0 || snapshot.path("reservedStarts").asInt(-1) < 0
          || (long) snapshot.path("reservedStarts").asInt() + externalStarts
              + positiveInt(object(plan.document(), "readingBudget"), "maxNewStarts") > proof.maxStarts()) throw invalid();
    }
    Set<String> duties = new java.util.TreeSet<>();
    for (JsonNode goal : goals) for (JsonNode ref : goal.at("/sourceMap/scopedReadingTask/scopeTaskRefs"))
      if (!ref.isTextual() || ref.asText().isBlank()) throw invalid(); else duties.add(ref.asText());
    if (duties.isEmpty()) throw invalid();
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.set("scopeDeclaration", prepared.declaration()); result.set("selection", prepared.selection());
    result.set("sourceProjection", prepared.sourceProjection()); result.set("providerIdentity", prepared.providerIdentity());
    if (plan.scopedLiveV3()) result.set("replacementWitnesses", prepared.replacementWitnesses());
    if (plan.scopedLiveV2()) result.set("validationBudget", liveValidationBudget(configuration, stores, base,
        positiveInt(object(plan.document(), "readingBudget"), "maxNewStarts")));
    result.set("sharedBudget", liveBudgetWire(proof)); result.set("goals", goals);
    if (budgetHistory == null) result.putNull("budgetAccounting"); else {
      ObjectNode account = budgetHistory.receipt().deepCopy(); account.set("trustedParent", trustedBudget); result.set("budgetAccounting", account);
    }
    ArrayNode scopeTasks = result.putArray("scopeTaskRefs"); duties.forEach(scopeTasks::add);
    result.set("materialDigests", liveMaterialDigests(goals)); return result;
  }

  private static void saveScopedLiveControlFailure(PrivateModelJobResultStore control, AnalysisRunId runId,
      String planSha256, RuntimeException failure) {
    if (control == null || runId == null || planSha256 == null || !planSha256.matches("[0-9a-f]{64}")
        || failure == null || !control.isBoundTo(runId, "ontology-scoped-live-control")) throw invalid();
    if (control.readTerminalFailure("control").isPresent()) return;
    control.writeTerminalFailure("control", JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-scoped-live-control-failure-v1")
        .put("runId", runId.value()).put("planSha256", planSha256)
        .put("reasonCode", "SCOPED_LIVE_CONTROL_FAILURE"));
  }

  private static void applyScopedLiveControlFailure(ObjectNode summary, ObjectNode counts,
      PrivateModelJobResultStore control, AnalysisRunId runId,
      org.sourceanalysis.app.runtime.AnalysisRunLifecycleState lifecycle, String planSha256) {
    if (control == null || runId == null || planSha256 == null || !planSha256.matches("[0-9a-f]{64}")
        || !control.isBoundTo(runId, "ontology-scoped-live-control")) throw invalid();
    ObjectNode failure = control.readTerminalFailure("control").orElse(null);
    if (failure == null) return;
    requireFields(failure, Set.of("schemaVersion", "runId", "planSha256", "reasonCode"));
    if (lifecycle != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED
        || !"ontology-scoped-live-control-failure-v1".equals(text(failure, "schemaVersion"))
        || !runId.value().equals(text(failure, "runId")) || !planSha256.equals(text(failure, "planSha256"))
        || !"SCOPED_LIVE_CONTROL_FAILURE".equals(text(failure, "reasonCode"))) throw invalid();
    summary.put("state", "CONTROL_FAILURE");
    summary.put("reasonCode", "SCOPED_LIVE_CONTROL_FAILURE");
  }

  private static String liveSummary(Configuration configuration, String command, AnalysisRunRequest request,
      AnalysisRunReference run, AnalysisRunOutput output, String planSha256) throws IOException {
    String base = SourceAnalysisCliCommandResult.compactBusinessViewJson(command, request, run, output);
    JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(base.getBytes(StandardCharsets.UTF_8)));
    if (!(parsed instanceof ObjectNode json)) throw invalid();
    var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), run.runId(), "ontology-refinement");
    ObjectNode report = journal.readActivityReadingPlan("scoped-live-execution").orElse(null);
    json.put("stage", "ONTOLOGY_SCOPED_LIVE_READING");
    ObjectNode counts = object(json, "counts"); ObjectNode summary = json.putObject("scopedLiveExecution");
    if (report == null) {
      summary.put("state", "NOT_RECORDED");
      if (run.lifecycleState() == org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.QUEUED) {
        summary.put("modelStarts", 0); counts.put("physicalStarts", 0); counts.put("stageTasks", 0);
      } else { summary.putNull("modelStarts"); counts.putNull("physicalStarts"); counts.putNull("stageTasks"); }
    }
    else {
      summary.put("state", "RECORDED");
      for (String field : List.of("modelStarts", "newModelStarts", "startAttempts", "unknownStarts")) summary.set(field, report.path(field).deepCopy());
      counts.set("physicalStarts", report.path("modelStarts").deepCopy()); counts.put("stageTasks", report.path("tasks").size());
      summary.set("tasks", report.path("tasks").deepCopy());
      FrozenConfiguration saved = reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
      if (saved.kind() == FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT) {
        summary.set("dispositions", org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
            .publicLiveDispositionSummary(array(report,"dispositions")));
        summary.set("supplements", org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
            .publicLiveSupplementSummary(array(report,"supplements")));
        ObjectNode execution = object(saved.document(), "refinementExecution");
        ObjectNode plan = object(execution, "plan"), frozenLive = object(execution, "livePreparation");
        ArrayNode observations = org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop
            .reopenScopedLiveObservations(journal,run.runId(),array(frozenLive,"goals"),report,
                positiveInt(object(plan,"readingBudget"),"maxNewStarts"));
        summary.set("scopeObservations",org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
            .publicLiveObservationSummary(observations));
      } else {
        summary.set("dispositions", report.path("dispositions").deepCopy());
        summary.set("supplements", report.path("supplements").deepCopy());
      }
    }
    if (run.lifecycleState() == org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED) {
      var control = new PrivateModelJobResultStore(configuration.journalDirectory(), run.runId(), "ontology-scoped-live-control");
      applyScopedLiveControlFailure(summary, counts, control, run.runId(), run.lifecycleState(), planSha256);
    }
    return json.toString();
  }

  private static ObjectNode liveReportWithoutRaw(ObjectNode report) {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    for (String key : List.of("modelStarts", "newModelStarts", "startAttempts", "unknownStarts", "tasks", "dispositions", "supplements")) out.set(key, report.path(key).deepCopy());
    if (report.has("scopeDecisionEvidence")) out.set("scopeDecisionEvidence", report.path("scopeDecisionEvidence").deepCopy());
    ArrayNode sessions = out.putArray("sessions");
    for (JsonNode session : array(report, "sessions")) {
      ObjectNode row = sessions.addObject().put("sessionRef", session.path("sessionRef").asText());
      row.set("questionRefs", session.path("questionRefs").deepCopy()); ArrayNode readings = row.putArray("readings");
      for (JsonNode reading : session.path("readings")) readings.addObject().put("taskKey", reading.at("/outcome/taskKey").asText());
    }
    return out;
  }

  private static ArrayNode liveStartedTaskRefs(ObjectNode report, PrivateModelJobResultStore journal) {
    ArrayNode refs = JsonNodeFactory.instance.arrayNode(); Set<String> seen = new LinkedHashSet<>();
    for (JsonNode task : array(report, "tasks")) {
      if (!task.isTextual() || task.asText().isBlank() || !seen.add(task.asText())) throw invalid();
      if (journal.readOntologyStarted(task.asText()).isPresent()) refs.add(task.asText());
    }
    return refs;
  }

  private static ObjectNode liveNativeInput(ObjectNode frozenLive, String snapshotId, ArrayNode sessions, ArrayNode executionTaskRefs) {
    String scopeVersion = frozenLive.at("/scopeDeclaration/schemaVersion").asText();
    ObjectNode input = JsonNodeFactory.instance.objectNode().put("schemaVersion",
        "ontology-scoped-live-scope-v3".equals(scopeVersion) ? "ontology-scoped-reading-input-v3" :
        "ontology-scoped-live-scope-v2".equals(scopeVersion)
            ? "ontology-scoped-reading-input-v2" : "ontology-scoped-reading-input-v1")
        .put("sourceSnapshotId", snapshotId);
    input.set("recordPreimages", object(object(frozenLive, "selection"), "recordPreimages").deepCopy());
    input.set("sourceUnits", array(object(frozenLive, "scopeDeclaration"), "sourceUnits").deepCopy());
    input.set("sessions", sessions.deepCopy()); input.set("executionTaskRefs", executionTaskRefs.deepCopy()); return input;
  }

  private static org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedScopedRelations
      verifyLiveNative(Configuration configuration, OpenedStores stores, SeparatedBusinessPlan plan,
          ObjectNode frozenLive, AnalysisRunId runId, ArrayNode sessions, ArrayNode executionTaskRefs,
          PrivateModelJobResultStore journal, PrivateModelJobResultStore.ReadingBudgetBinding shared) throws IOException {
    AnalysisRunId baseRun = plan.baseViewCheckpoint().address().runId();
    var base = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), baseRun);
    AnalysisRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), baseRun).orElseThrow(OntologyConfiguredRuntime::invalid);
    var reader = configuredArtifactReader(configuration, stores, baseRun, BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
    if (!(reader instanceof OntologyArtifactReader concrete)) throw invalid();
    ObjectNode input = liveNativeInput(frozenLive, base.request().selectedSourceBasis().snapshotId().value(), sessions, executionTaskRefs);
    if (plan.scopedLiveV3()) {
      ObjectNode report = journal.readActivityReadingPlan("scoped-live-execution").orElseThrow(OntologyConfiguredRuntime::invalid);
      ArrayNode reopened = org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop
          .reopenScopedLiveSessions(journal, runId, array(frozenLive, "goals"), report);
      if (!reopened.equals(sessions)) throw invalid();
      input.set("scopeObservations", org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop
          .reopenScopedLiveObservations(journal, runId, array(frozenLive, "goals"), report,
              positiveInt(object(plan.document(), "readingBudget"), "maxNewStarts")));
      ArrayNode replacements = input.putArray("evidenceReplacements");
      for (JsonNode group : array(object(frozenLive,"scopeDeclaration"),"scopes"))
        if (group.path("evidenceReplacements").isArray()) replacements.addAll((ArrayNode) group.path("evidenceReplacements"));
    }
    var sources = refinementSourceReader(stores).reopen(new VerifiedSourceInventoryReference(
        base.request().selectedSourceBasis().preparedSource().publication()),
        org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.scopedSourcePaths(input));
    if (plan.scopedLiveV3()) {
      ObjectNode report = journal.readActivityReadingPlan("scoped-live-execution").orElseThrow(OntologyConfiguredRuntime::invalid);
      var verified = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.openNativeScopedReadingsV3(
          concrete, baseRun, output, input, sources, text(plan.document(), "expectedBaseCatalogSha256"), journal,
          runId, shared, frozenLive, report, positiveInt(object(plan.document(), "readingBudget"), "maxNewStarts"));
      return plan.usesSemanticCitationPublication() ? verified.withSemanticCitationLifecyclePublication() : verified;
    }
    return org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.openNativeScopedReadings(
        concrete, baseRun, output, input, sources, text(plan.document(), "expectedBaseCatalogSha256"), journal, runId, shared);
  }

  private static OntologyRunOutput executeLiveScope(Configuration configuration, OpenedStores stores,
      SeparatedBusinessPlan plan, ObjectNode frozenLive, PersistedAnalysisRunRequest base,
      AnalysisRunId runId, ArtifactControls controls) throws IOException {
    ObjectNode actual = liveFrozenPreparation(configuration, stores, plan, base, object(frozenLive, "scopeDeclaration"), null, array(frozenLive, "goals"));
    if (!sameCanonical(actual, frozenLive)) throw invalid();
    var proof = liveBudgetProof(configuration, base.request().ontologyInputs().modelExecutionConfigurationRef(),
        base.request().selectedSourceBasis(), base.analysisRun().runId(), object(plan.document(), "readingBudget"));
    var config = modelConfiguration(configuration, runId, base.request().ontologyInputs().profile(),
        object(frozenLive, "providerIdentity"), true, true);
    int concurrency = positiveInt(object(plan.document(), "readingBudget"), "maxConcurrency");
    Map<String, Integer> caps = new LinkedHashMap<>();
    config.providers().forEach((key, provider) -> caps.put(key, Math.min(provider.maxConcurrentJobs(), concurrency)));
    var executor = new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(concurrency, caps);
    var journal = new PrivateModelJobResultStore(config.journalDirectory(), runId, "ontology-refinement");
    var shared = journal.bindOntologyReadingBudget(proof.sourceBasisSha256(), proof.completeGeneratedEntryIds(), proof.maxStarts(), proof.cohortMaxConcurrency());
    if (!shared.cohortId().equals(proof.cohortId())) throw invalid();
    for (JsonNode value : array(frozenLive, "goals")) if (value.path("stableIdentity").isTextual()) {
      ObjectNode anchor = object((ObjectNode) value, "originalAnchor");
      journal.bindOntologyNativeRecordCorrectionAnchor(shared, text(anchor, "sourceBasisSha256"), text(anchor, "taskRef"),
          text(anchor, "category"), text(anchor, "path"), text(anchor, "receiptSha256"), text(anchor, "stableIdentity"));
    }
    var scope = new OntologyRefinementInput.Scope(sha256(CANONICAL.encodeCanonical(object(frozenLive, "scopeDeclaration")).copyToByteArray()),
        strictSortedStrings(array(frozenLive, "scopeTaskRefs")));
    var budget = new OntologyRefinementInput.Budget("scoped-live:" + proof.cohortId(), proof.maxStarts(), concurrency, 0);
    var refiner = new org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner(config.binding("ontologyEntryPair", 0), executor, journal);
    ObjectNode report = new org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop(journal)
        .executeScopedLive(runId, scope, budget, shared, refiner, array(frozenLive, "goals"),
            positiveInt(object(plan.document(), "readingBudget"), "maxNewStarts"));
    journal.writeDecision("scoped-live-execution", liveReportWithoutRaw(report));
    ArrayNode sessions = array(report, "sessions"); if (sessions.isEmpty()) throw new IllegalStateException("SCOPED_LIVE_NO_REVIEWED_SESSION");
    var verified = verifyLiveNative(configuration, stores, plan, frozenLive, runId, sessions, liveStartedTaskRefs(report, journal), journal, shared);
    var publication = new OntologyCatalogPublisher(stores.outputModules(), stores.evidenceSteps(), stores.outputModules(), controls)
        .publishScopedRelations(runId, controls, verified, RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId)
            .request().ontologyInputs().modelExecutionConfigurationRef());
    OntologyRunOutput inherited = verified.originalOutput();
    return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null, publication.checkpoint(),
        inherited.evidencePublication(), inherited.sourceBasis(), inherited.manifestFingerprint(), inherited.executionComplete(),
        inherited.contractComplete(), inherited.requiredScopeComplete(), inherited.semanticReviewState());
  }

  private record ScopedRelationPreparation(ObjectNode input,
      org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedScopedRelations verified) {}

  private static ScopedRelationPreparation prepareScopedRelations(Configuration configuration,
      OpenedStores stores, SeparatedBusinessPlan plan, ObjectNode frozenInput) throws IOException {
    if (!plan.scopedRelations()) throw invalid();
    ObjectNode input = frozenInput == null
        ? currentCorrectionObject(readCurrentCorrectionFile(SeparatedFileDeclaration.parse(object(plan.document(), "scopedRelations"))))
        : frozenInput.deepCopy();
    var declared = SeparatedFileDeclaration.parse(object(plan.document(), "scopedRelations"));
    if (!declared.sha256().equals(sha256(CANONICAL.encodeCanonical(input).copyToByteArray()))) throw invalid();
    AnalysisRunId baseRun = plan.baseViewCheckpoint().address().runId();
    var source = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), baseRun);
    AnalysisRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), baseRun)
        .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (source.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || output.ontologyOutput() == null || !plan.baseViewCheckpoint().equals(output.ontologyOutput().catalogCheckpoint())
        || !source.request().selectedSourceBasis().equals(output.selectedSourceBasis())
        || source.request().selectedSourceBasis().kind() != SelectedSourceBasis.Kind.PREPARED_V1) throw invalid();
    var artifactReader = configuredArtifactReader(configuration, stores, baseRun, BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
    if (!(artifactReader instanceof OntologyArtifactReader concrete)) throw invalid();
    var sources = refinementSourceReader(stores).reopen(new VerifiedSourceInventoryReference(
        source.request().selectedSourceBasis().preparedSource().publication()),
        org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.scopedSourcePaths(input));
    var verified = plan.scopedRepairs()
        ? org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.openScopedRepairs(concrete,
            baseRun,output,input,sources,object(plan.document(),"expectedReviewJobs"),text(plan.document(),"expectedBaseCatalogSha256"))
        : org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.openScopedRelations(concrete,
            baseRun, output, input, sources, text(plan.document(), "expectedReviewAuthor"),text(plan.document(), "expectedBaseCatalogSha256"));
    FrozenConfiguration parentFrozen = reopenFrozen(configuration, source.request().ontologyInputs().modelExecutionConfigurationRef());
    ObjectNode parentPlan = object(object(parentFrozen.document(), "refinementExecution"), "plan");
    if (!sameCanonical(object(parentPlan, "semanticHandoffCheckpoint"),
        OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))) throw invalid();
    return new ScopedRelationPreparation(input, verified);
  }

  private record CompositionPreparation(ObjectNode input,
      org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.Verified verified) {}

  private static CompositionPreparation prepareReviewedCompositions(Configuration configuration,
      OpenedStores stores, SeparatedBusinessPlan plan, ObjectNode frozenInput) throws IOException {
    if (!plan.reviewedCompositions()) throw invalid();
    ObjectNode input = frozenInput == null
        ? currentCorrectionObject(readCurrentCorrectionFile(SeparatedFileDeclaration.parse(object(plan.document(), "reviewedCompositions"))))
        : frozenInput.deepCopy();
    var declared = SeparatedFileDeclaration.parse(object(plan.document(), "reviewedCompositions"));
    if (!declared.sha256().equals(sha256(CANONICAL.encodeCanonical(input).copyToByteArray()))) throw invalid();
    AnalysisRunId baseRun = plan.baseViewCheckpoint().address().runId();
    var source = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), baseRun);
    AnalysisRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), baseRun)
        .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (source.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || output.ontologyOutput() == null || !plan.baseViewCheckpoint().equals(output.ontologyOutput().catalogCheckpoint())
        || !source.request().selectedSourceBasis().equals(output.selectedSourceBasis())
        || source.request().selectedSourceBasis().kind() != SelectedSourceBasis.Kind.PREPARED_V1) throw invalid();
    var artifactReader = configuredArtifactReader(configuration, stores, baseRun, BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
    if (!(artifactReader instanceof OntologyArtifactReader concrete)) throw invalid();
    var sources = refinementSourceReader(stores).reopen(new VerifiedSourceInventoryReference(
        source.request().selectedSourceBasis().preparedSource().publication()),
        org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.sourcePaths(input));
    var verified = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.open(concrete,
        baseRun, output, input, sources, text(plan.document(), "expectedReviewAuthor"),
        text(plan.document(), "expectedBaseCatalogSha256"));
    if (!plan.semanticHandoffCheckpoint().equals(verified.handoffCheckpoint())) throw invalid();
    return new CompositionPreparation(input, verified);
  }

  private record EvidenceHistoryOwner(AnalysisRunOutput output, FrozenConfiguration frozen,
      CanonicalModuleArtifactStore modules) {}

  private static EvidenceHistoryOwner evidenceHistoryOwner(Configuration configuration, OpenedStores stores,
      ModulePublicationReference checkpoint) throws IOException {
    AnalysisRunId run = checkpoint.address().runId();
    var request = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(),run);
    AnalysisRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(),run)
        .orElseThrow(() -> new IllegalArgumentException("EVIDENCE_HISTORY_PARENT_MISMATCH"));
    if (request.analysisRun().lifecycleState()!=org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || request.request().requestKind()!=AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || output.ontologyOutput()==null || !checkpoint.equals(output.ontologyOutput().catalogCheckpoint())
        || !request.request().selectedSourceBasis().equals(output.selectedSourceBasis()))
      throw new IllegalArgumentException("EVIDENCE_HISTORY_PARENT_MISMATCH");
    FrozenConfiguration frozen = reopenFrozen(configuration,request.request().ontologyInputs().modelExecutionConfigurationRef());
    return new EvidenceHistoryOwner(output,frozen,stores.withOutputRegistry(frozenOutputRegistry(frozen)).outputModules());
  }

  private static org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedScopedRelations
      prepareEvidenceHistory(Configuration configuration, OpenedStores stores, SeparatedBusinessPlan plan,
          ObjectNode expectedBinding) throws IOException {
    if (!plan.evidenceHistory()) throw invalid();
    ObjectNode doc = plan.document(), selection = object(doc,"evidenceHistorySelection");
    ModulePublicationReference oldRef = SeparatedBusinessPlan.checkpoint(object(selection,"oldAdoptionCheckpoint"));
    ModulePublicationReference currentRef = plan.baseViewCheckpoint();
    EvidenceHistoryOwner current = evidenceHistoryOwner(configuration,stores,currentRef);
    EvidenceHistoryOwner old = evidenceHistoryOwner(configuration,stores,oldRef);
    if (current.frozen().kind()!=FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW || old.frozen().kind()!=FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW)
      throw new IllegalArgumentException("EVIDENCE_HISTORY_PARENT_MISMATCH");
    ObjectNode currentExecution = object(current.frozen().document(),"refinementExecution");
    ObjectNode oldExecution = object(old.frozen().document(),"refinementExecution");
    ObjectNode handoff = OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint());
    if (!object(currentExecution,"baseViewCheckpoint").equals(OntologyPublicationSupport.metadataNode(oldRef))
        || !handoff.equals(object(currentExecution,"semanticHandoffCheckpoint"))
        || !handoff.equals(object(oldExecution,"semanticHandoffCheckpoint"))
        || !current.output().selectedSourceBasis().equals(old.output().selectedSourceBasis()))
      throw new IllegalArgumentException("EVIDENCE_HISTORY_PARENT_MISMATCH");
    ModulePublicationReference ancestorRef = SeparatedBusinessPlan.checkpoint(object(oldExecution,"baseViewCheckpoint"));
    EvidenceHistoryOwner ancestor = evidenceHistoryOwner(configuration,stores,ancestorRef);
    var reader = configuredArtifactReader(configuration,stores,currentRef.address().runId(),BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
    if (!(reader instanceof OntologyArtifactReader concrete)) throw invalid();
    var history = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.openEvidenceHistory(
        concrete,current.output(),text(doc,"expectedBaseCatalogSha256"),current.modules(),old.modules(),oldRef,ancestor.modules(),ancestorRef,
        new PrivateModelJobResultStore(configuration.journalDirectory(),oldRef.address().runId(),"ontology-refinement"),
        new PrivateModelJobResultStore(configuration.journalDirectory(),currentRef.address().runId(),"ontology-refinement"),
        array(object(object(oldExecution,"livePreparation"),"scopeDeclaration"),"sourceUnits"),
        array(object(object(currentExecution,"livePreparation"),"scopeDeclaration"),"sourceUnits"),selection);
    if (plan.usesSemanticCitationPublication()) history = history.withSemanticCitationLifecyclePublication();
    if (expectedBinding!=null && !sameCanonical(expectedBinding,history.binding()))
      throw new IllegalArgumentException("EVIDENCE_HISTORY_FROZEN_DRIFT");
    return history;
  }

  private static PrivateModelJobResultStore evidenceHistoryControl(Configuration config,AnalysisRunId run) {
    return new PrivateModelJobResultStore(config.journalDirectory(),run,"ontology-evidence-history-control");
  }

  private static final Set<String> EVIDENCE_HISTORY_FAILURES = Set.of("EVIDENCE_HISTORY_PARENT_MISMATCH",
      "EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION","EVIDENCE_HISTORY_VALUE_CHAIN_MISMATCH",
      "EVIDENCE_HISTORY_CITATION_MISMATCH","EVIDENCE_HISTORY_SLOT_ALREADY_RETIRED","EVIDENCE_HISTORY_FROZEN_DRIFT",
      "EVIDENCE_HISTORY_EXECUTION_FAILED");

  private static String evidenceHistoryFailure(Throwable error) {
    for (Throwable cause=error;cause!=null && cause.getCause()!=cause;cause=cause.getCause()) {
      String message = cause.getMessage();
      if (message == null) continue;
      for (String reason : EVIDENCE_HISTORY_FAILURES) if (message.equals(reason) || message.endsWith(":"+reason)) return reason;
    }
    return "EVIDENCE_HISTORY_EXECUTION_FAILED";
  }

  private static String evidenceHistorySummary(Configuration configuration,String summary,
      AnalysisRunReference run, String planSha) throws IOException {
    String reason = null;
    if (run.lifecycleState()==org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED) {
      var result = evidenceHistoryControl(configuration,run.runId()).readTerminalFailure("control");
      if (result.isPresent()) {
        ObjectNode row = result.orElseThrow();
        requireFields(row,Set.of("runId","planSha256","reasonCode"));
        reason = text(row,"reasonCode");
        if (!run.runId().value().equals(text(row,"runId")) || !planSha.equals(text(row,"planSha256"))
            || !EVIDENCE_HISTORY_FAILURES.contains(reason)) throw invalid();
      }
    }
    return SourceAnalysisCliCommandResult.evidenceHistoryJson(summary,run.lifecycleState(),reason);
  }

  private static int startSeparatedBusiness(
      Configuration configuration, Arguments arguments, PrintWriter output,
      SeparatedBusinessPlan plan) throws IOException {
    if (arguments.scoped() || arguments.firstRoundModelBatch() != null
        || arguments.nativeCorrectionGoal() != null) throw invalid();
    precheckCurrentAcceptance(plan);
    try (OpenedStores stores = OpenedStores.open(configuration)) {
      ModulePublicationReference declaredCheckpoint = plan.inputCheckpoint();
      var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress)
          declaredCheckpoint.address();
      PersistedAnalysisRunRequest source =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), address.runId());
      AnalysisRunRequest sourceRequest = source.request();
      if (sourceRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) throw invalid();
      OntologyRunInputs sourceInputs = sourceRequest.ontologyInputs();
      if (sourceInputs.operation() != OntologyRunInputs.Operation.CATALOG
          || sourceInputs.scopeSelection() == null || sourceInputs.firstRoundCheckpoint() != null) throw invalid();
      ObjectNode sourceWire = ONTOLOGY_CODEC.requestJson(sourceRequest);
      if (!CANONICAL.encodeCanonical(sourceWire).equals(source.canonicalJson())) throw invalid();
      ArtifactControls controls = refinementOutputControls(sourceInputs.evidenceInput().expectedControls(), stores);
      ObjectNode frozen = separatedBusinessFrozen(configuration, plan, source, sourceWire, controls);
      if (plan.evidenceHistory()) {
        var verified = prepareEvidenceHistory(configuration,stores,plan,null);
        object(frozen,"refinementExecution").set("evidenceHistoryBinding",verified.binding());
        validateFrozenAdoptedCitationHistoryMigration(frozen);
      } else if (plan.scopedLive()) {
        ObjectNode live = liveFrozenPreparation(configuration, stores, plan, source, null, null, null);
        boolean eligible = false; for (JsonNode goal : array(live, "goals")) if (!"BLOCKED".equals(goal.path("initialStage").asText())) eligible = true;
        if (!eligible) throw new IllegalStateException("SCOPED_LIVE_NO_ELIGIBLE_GOALS");
        object(frozen, "refinementExecution").set("livePreparation", live);
        if (plan.scopedLiveV3()) validateFrozenScopedLiveCitationReplacement(frozen); else if (plan.scopedLiveV2()) validateFrozenScopedLiveDependencyAndReview(frozen); else validateFrozenScopedLiveReview(frozen);
      } else if (plan.scopedRelations()) {
        var prepared = prepareScopedRelations(configuration, stores, plan, null);
        object(frozen, "refinementExecution").set("scopedRelationInput", prepared.input());
        object(frozen, "refinementExecution").set("scopedRelationBinding", prepared.verified().binding());
        if(plan.scopedRepairs())validateFrozenSavedScopedCorrections(frozen);else validateFrozenSavedScopedRelations(frozen);
      } else if (plan.reviewedCompositions()) {
        var prepared = prepareReviewedCompositions(configuration, stores, plan, null);
        object(frozen, "refinementExecution").set("compositionInput", prepared.input());
        object(frozen, "refinementExecution").set("compositionBinding", prepared.verified().binding());
        validateFrozenReviewedCompositions(frozen);
      } else if (plan.currentRecordCorrection()) {
        var prepared = prepareCurrentRecordCorrection(configuration, stores, plan,
            sourceRequest.selectedSourceBasis(), source.analysisRun().runId());
        object(frozen, "refinementExecution").set("currentBinding", prepared.binding());
        validateFrozenCurrentRecordCorrection(frozen);
      } else if (plan.compactReadiness()) {
        var context = org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadiness.open(
            separatedCurrentViewStore(configuration, stores, plan, null),
            plan.semanticHandoffCheckpoint(), plan.baseViewCheckpoint());
        Prepared inherited = new Prepared(context.sourceInputs(), context.sourceBasis(), null, controls,
            JsonNodeFactory.instance.objectNode(), null, null, null);
        if (!context.sourceBasis().equals(sourceRequest.selectedSourceBasis())
            || !sourceInputs.equals(inherited.inputs(sourceInputs.modelExecutionConfigurationRef()))) throw invalid();
        ObjectNode binding = compactReadinessBinding(context, plan);
        object(frozen, "refinementExecution").set("compactBinding", binding);
        validateFrozenCompactBusinessReadiness(frozen);
      } else if (plan.scopedReference()) {
        var base = new OntologyArtifactReader(separatedCurrentViewStore(configuration, stores, plan, null), stores.evidenceSteps())
            .reopenCurrentBusinessView(plan.baseViewCheckpoint());
        ObjectNode evidence = OntologyBusinessViewImport.prepareBusinessReadinessEvidence(base, object(plan.document(),"selection"));
        ObjectNode exec = object(frozen,"refinementExecution");
        exec.set("scopedReferenceEvidence",evidence);
        exec.put("scopedReferenceEvidenceSha256",sha256(CANONICAL.encodeCanonical(evidence).copyToByteArray()));
        validateFrozenScopedReferenceBusinessView(frozen);
      } else if (plan.adoptionPlan() == null) validateFrozenSeparatedHandoffOrView(frozen);
      else if ("ontology-refinement-plan-v14".equals(plan.document().path("schemaVersion").asText())) validateFrozenCompatibleReviewedSourceBusinessView(frozen);
      else if ("ontology-refinement-plan-v13".equals(plan.document().path("schemaVersion").asText())) validateFrozenScopedSourceBusinessView(frozen);
      else if ("ontology-refinement-plan-v12".equals(plan.document().path("schemaVersion").asText())) validateFrozenIndependentSourceBusinessView(frozen);
      else validateFrozenProtectedCorrespondenceBusinessView(frozen);
      ArtifactReference frozenRef = writeFrozen(configuration, frozen);
      Prepared prepared = new Prepared(sourceInputs, sourceRequest.selectedSourceBasis(), null,
          controls, frozen, null, null, null);
      AnalysisRunRequest request = AnalysisRunRequest.ontology(
          prepared.inputs(frozenRef), sourceRequest.selectedSourceBasis());
      AnalysisRunReference queued = new LocalRepositoryAnalysisAgent(stores.store()).start(request);
      if (arguments.json()) {
        output.println(plan.evidenceHistory()
            ? evidenceHistorySummary(configuration,SourceAnalysisCliCommandResult.compactBusinessViewJson("start",request,queued,null),queued,plan.sha256())
            : plan.scopedLive() ? liveSummary(configuration, "start", request, queued, null, plan.sha256())
            : plan.currentRecordCorrection()
            ? currentCorrectionSummary(configuration, stores, "start", request, queued, null, plan)
            : plan.compactReadiness() || plan.reviewedCompositions() || plan.scopedRelations()
            ? SourceAnalysisCliCommandResult.compactBusinessViewJson("start", request, queued, null)
            : SourceAnalysisCliCommandResult.json("start", request, queued, null));
      } else {
        output.printf("runId=%s%n", queued.runId().value());
        output.printf("lifecycleState=%s%n", queued.lifecycleState());
      }
      return 0;
    }
  }

  private static int executeStep(
      Configuration configuration, Arguments arguments, PrintWriter output) throws IOException {
    if (arguments.runId() == null) {
      throw invalid();
    }
    if (arguments.target() == Target.REFINEMENT && arguments.refinementPlan() == null) {
      throw invalid();
    }
    if (arguments.target() != Target.REFINEMENT && arguments.refinementPlan() != null) {
      throw invalid();
    }

    try (OpenedStores stores = OpenedStores.open(configuration)) {
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), arguments.runId());
      AnalysisRunRequest request = persisted.request();
      if (request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) {
        throw invalid();
      }
      OntologyRunInputs savedInputs = request.ontologyInputs();
      if ((arguments.target() == Target.SINGLE)
          != (savedInputs.operation() == OntologyRunInputs.Operation.SINGLE)) {
        throw invalid();
      }

      FrozenConfiguration savedFrozen = reopenFrozen(configuration, savedInputs.modelExecutionConfigurationRef());
      if (savedFrozen.kind() == FrozenConfigurationKind.ADOPTED_CITATION_HISTORY_MIGRATION || savedFrozen.kind() == FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT || savedFrozen.kind() == FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW || savedFrozen.kind() == FrozenConfigurationKind.SCOPED_LIVE_REVIEW || savedFrozen.kind() == FrozenConfigurationKind.SAVED_SCOPED_CORRECTIONS || savedFrozen.kind() == FrozenConfigurationKind.SAVED_SCOPED_RELATIONS || savedFrozen.kind() == FrozenConfigurationKind.REVIEWED_COMPOSITIONS || savedFrozen.kind() == FrozenConfigurationKind.SEPARATED_HANDOFF_OR_VIEW || savedFrozen.kind() == FrozenConfigurationKind.LEGACY_REVIEWED_VIEW_ADOPTION || savedFrozen.kind() == FrozenConfigurationKind.SEMANTIC_CURRENT_BUSINESS_VIEW || savedFrozen.kind() == FrozenConfigurationKind.RESOLVED_SEMANTIC_BUSINESS_VIEW || (savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_CORRESPONDENCE_BUSINESS_VIEW || savedFrozen.kind() == FrozenConfigurationKind.INDEPENDENT_SOURCE_BUSINESS_VIEW || savedFrozen.kind() == FrozenConfigurationKind.SCOPED_SOURCE_BUSINESS_VIEW || savedFrozen.kind() == FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW || savedFrozen.kind() == FrozenConfigurationKind.SCOPED_REFERENCE_BUSINESS_VIEW || savedFrozen.kind() == FrozenConfigurationKind.COMPACT_BUSINESS_READINESS || savedFrozen.kind() == FrozenConfigurationKind.CURRENT_RECORD_CORRECTION)) {
        return executeSeparatedBusiness(configuration, stores, arguments, output, request, savedFrozen);
      }

      ModulePublicationReference first = savedInputs.firstRoundCheckpoint();
      boolean scopedRun = savedInputs.scopeSelection() != null;
      boolean scopedRefinement =
          scopedRun
              && arguments.target() == Target.REFINEMENT
              && (RefinementPlan.load(arguments.refinementPlan()).isScopedBusinessView()
                  || RefinementPlan.load(arguments.refinementPlan()).isReviewedScopedBusinessView()
                  || RefinementPlan.load(arguments.refinementPlan()).usesReferenceBindingContract()
                  || RefinementPlan.load(arguments.refinementPlan()).isCanonicalRelationAdoption()
                  || RefinementPlan.load(arguments.refinementPlan()).isProtectedTargetCorrection());
      if ((arguments.target().requiresFirstRound() && !scopedRun)
              != (arguments.firstRoundModelBatch() != null)
          || (scopedRun
              && ((arguments.target() == Target.REFINEMENT && !scopedRefinement) || first != null)))
        throw invalid();
      if (arguments.target().requiresFirstRound() && !scopedRun) {
        ModulePublicationReference supplied =
            reopenFirstRound(stores, arguments.firstRoundModelBatch());
        if (!supplied.equals(first)) {
          throw invalid();
        }
      }

      PersistedOntologyRunExecutor executor =
          preflightExecutor(
              configuration,
              stores,
              arguments.target(),
              first,
              request,
              savedInputs,
              arguments.refinementPlan());

      RepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(
              stores.store(),
              RepositoryAnalysisRunCoordinator.configured(executor::execute),
              null,
              new OntologyArtifactReader(stores.outputModules(), stores.evidenceSteps()));
      AnalysisStepExecutionRequest execution =
          new AnalysisStepExecutionRequest(
              arguments.runId(),
              arguments.target() == Target.SINGLE
                  ? AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY
                  : scopedRun
                      ? AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY
                      : AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY,
              arguments.firstRoundModelBatch(),
              null);
      AnalysisRunReference completed = agent.executeStep(execution);
      if (arguments.json()) {
        var inspection = agent.inspect(completed.runId().value());
        output.println(
            SourceAnalysisCliCommandResult.json(
                "execute-step", request, inspection.analysisRun(), inspection.output(),
                scopedRun && arguments.target() != Target.REFINEMENT
                    ? scopedSummaryKinds(savedFrozen.document, savedInputs) : Set.of()));
      } else {
        output.printf("runId=%s%n", completed.runId().value());
        output.printf("lifecycleState=%s%n", completed.lifecycleState());
      }
      return 0;
    }
  }

  private static int executeSeparatedBusiness(
      Configuration configuration, OpenedStores stores, Arguments arguments, PrintWriter output,
      AnalysisRunRequest request, FrozenConfiguration frozen) throws IOException {
    if (arguments.target() != Target.REFINEMENT || arguments.firstRoundModelBatch() != null
        || request.ontologyInputs().scopeSelection() == null) throw invalid();
    SeparatedBusinessPlan plan = SeparatedBusinessPlan.load(arguments.refinementPlan());
    ObjectNode execution = object(frozen.document(), "refinementExecution");
    if (!plan.sha256().equals(text(execution, "planSha256"))
        || !plan.document().equals(object(execution, "plan"))) throw invalid();
    AnalysisRunRequest source = usesPersistedSeparatedSource(plan)
        ? RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), plan.inputCheckpoint().address().runId()).request()
        : ONTOLOGY_CODEC.requestFromJson(object(execution, "sourceRequest"));
    Prepared binding = new Prepared(source.ontologyInputs(), source.selectedSourceBasis(), null,
        refinementOutputControls(source.ontologyInputs().evidenceInput().expectedControls(), stores),
        frozen.document(), null, null, null);
    if (!request.ontologyInputs().equals(binding.inputs(request.ontologyInputs().modelExecutionConfigurationRef()))
        || !request.selectedSourceBasis().equals(source.selectedSourceBasis())
        || (usesPersistedSeparatedSource(plan) && (!object(frozen.document(), "sourceBasis").equals(sourceBasisNode(source.selectedSourceBasis()))
            || !sameFrozenProfile(object(frozen.document(), "profile"), source.ontologyInputs().profile())
            || !referenceNode(source.ontologyInputs().modelExecutionConfigurationRef()).equals(object(execution, "budgetSourceConfigurationRef"))))
        || !controlsNode(binding.outputControls()).equals(object(frozen.document(), "outputControls"))) throw invalid();
    OntologyRefinementExecutionContext context = OntologyRefinementExecutionContext.separatedBusinessView(
        (runId, controls) -> executeSeparatedBusinessWork(configuration, stores, plan, execution, runId, controls,
            frozen.kind() == FrozenConfigurationKind.SEMANTIC_CURRENT_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.RESOLVED_SEMANTIC_BUSINESS_VIEW || (frozen.kind() == FrozenConfigurationKind.PROTECTED_CORRESPONDENCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.INDEPENDENT_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.SCOPED_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.SCOPED_REFERENCE_BUSINESS_VIEW),
            frozen.kind() == FrozenConfigurationKind.RESOLVED_SEMANTIC_BUSINESS_VIEW || (frozen.kind() == FrozenConfigurationKind.PROTECTED_CORRESPONDENCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.INDEPENDENT_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.SCOPED_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.SCOPED_REFERENCE_BUSINESS_VIEW),
            (frozen.kind() == FrozenConfigurationKind.PROTECTED_CORRESPONDENCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.INDEPENDENT_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.SCOPED_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.SCOPED_REFERENCE_BUSINESS_VIEW)));
    PersistedOntologyRunExecutor executor = new PersistedOntologyRunExecutor(
        stores.store(), ignored -> { throw invalid(); }, stores.outputModules(), stores.evidenceSteps(),
        ignored -> { throw invalid(); }, binding.outputControls(), null, context);
    RepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(
        stores.store(), RepositoryAnalysisRunCoordinator.configured(executor::execute), null,
        new OntologyArtifactReader(stores.outputModules(), stores.evidenceSteps()));
    AnalysisRunReference completed;
    try {
      completed = agent.executeStep(new AnalysisStepExecutionRequest(arguments.runId(),
          AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY, null, null));
    } catch (RuntimeException failure) {
      completed = RunStoreBootstrap.reopenAnalysisRun(stores.store(), arguments.runId());
      if (completed.lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED
          || RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), arguments.runId()).isPresent()) throw failure;
      if (plan.currentRecordCorrection() && frozen.kind() == FrozenConfigurationKind.CURRENT_RECORD_CORRECTION)
        saveCurrentCorrectionControlFailure(configuration, stores, plan, completed.runId(), failure);
      if (plan.evidenceHistory()) {
        var control = evidenceHistoryControl(configuration,completed.runId());
        if (control.readTerminalFailure("control").isEmpty())
          control.writeTerminalFailure("control",JsonNodeFactory.instance.objectNode()
              .put("runId",completed.runId().value()).put("planSha256",plan.sha256())
              .put("reasonCode",evidenceHistoryFailure(failure)));
      }
      if (plan.scopedLive())
        saveScopedLiveControlFailure(new PrivateModelJobResultStore(configuration.journalDirectory(), completed.runId(),
            "ontology-scoped-live-control"), completed.runId(), plan.sha256(), failure);
    }
    if (arguments.json()) {
      var inspection = agent.inspect(completed.runId().value());
      output.println(plan.evidenceHistory()
          ? evidenceHistorySummary(configuration,SourceAnalysisCliCommandResult.compactBusinessViewJson("execute-step",request,inspection.analysisRun(),inspection.output()),inspection.analysisRun(),plan.sha256())
          : plan.scopedLive() ? liveSummary(configuration, "execute-step", request, inspection.analysisRun(), inspection.output(), plan.sha256())
          : plan.currentRecordCorrection() && frozen.kind() == FrozenConfigurationKind.CURRENT_RECORD_CORRECTION
          ? currentCorrectionSummary(configuration, stores, "execute-step", request,
              inspection.analysisRun(), inspection.output(), plan)
          : plan.compactReadiness() || plan.reviewedCompositions() || plan.scopedRelations()
          ? SourceAnalysisCliCommandResult.compactBusinessViewJson("execute-step", request,
              inspection.analysisRun(), inspection.output())
          : SourceAnalysisCliCommandResult.json("execute-step", request,
              inspection.analysisRun(), inspection.output()));
    } else {
      output.printf("runId=%s%n", completed.runId().value());
      output.printf("lifecycleState=%s%n", completed.lifecycleState());
    }
    return separatedResultExitCode(plan.currentRecordCorrection(), plan.scopedRelations() || plan.scopedLive() || plan.evidenceHistory(), completed.lifecycleState());
  }

  private static int separatedResultExitCode(boolean currentCorrection, boolean scopedRelations,
      org.sourceanalysis.app.runtime.AnalysisRunLifecycleState state) {
    return (currentCorrection || scopedRelations)
        && state == org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED ? 2 : 0;
  }

  private static OntologyRunOutput executeSeparatedBusinessWork(
      Configuration configuration, OpenedStores stores, SeparatedBusinessPlan plan, ObjectNode execution,
      AnalysisRunId runId, ArtifactControls controls, boolean completeSemantics, boolean resolveSemantics, boolean protectedCorrespondence) {
    ModulePublicationReference checkpoint = plan.inputCheckpoint();
    var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) checkpoint.address();
    PersistedAnalysisRunRequest saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), address.runId());
    if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || (!plan.compactReadiness() && !plan.currentRecordCorrection() && !plan.reviewedCompositions() && !plan.scopedRelations() && !plan.scopedLive() && !plan.evidenceHistory()
            && !sameCanonical(ONTOLOGY_CODEC.requestJson(saved.request()), object(execution, "sourceRequest")))
        || !referenceNode(new ArtifactReference(saved.analysisRun().analysisRunRequestReference().analysisRunRequestId(),
            saved.analysisRun().analysisRunRequestReference().sha256())).equals(object(execution, "sourceRequestReference"))) throw invalid();
    OntologyRunOutput current = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), address.runId())
        .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
    if (current == null || !checkpoint.equals(current.catalogCheckpoint())
        || !saved.request().selectedSourceBasis().equals(current.sourceBasis())
        || !saved.request().ontologyInputs().evidenceInput().step05Reference().equals(current.evidencePublication())
        || !saved.request().ontologyInputs().manifestFingerprint().equals(current.manifestFingerprint())) throw invalid();
    if (plan.evidenceHistory()) {
      try {
        var verified = prepareEvidenceHistory(configuration,stores,plan,object(execution,"evidenceHistoryBinding"));
        var publication = new OntologyCatalogPublisher(stores.outputModules(),stores.evidenceSteps(),stores.outputModules(),controls)
            .publishScopedRelations(runId,controls,verified,
                RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(),runId).request()
                    .ontologyInputs().modelExecutionConfigurationRef());
        return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,null,publication.checkpoint(),
            current.evidencePublication(),current.sourceBasis(),current.manifestFingerprint(),current.executionComplete(),
            current.contractComplete(),current.requiredScopeComplete(),current.semanticReviewState());
      } catch (IOException unavailable) { throw new IllegalStateException("EVIDENCE_HISTORY_EXECUTION_FAILED",unavailable); }
    }
    if (plan.scopedLive()) {
      try { return executeLiveScope(configuration, stores, plan, object(execution, "livePreparation"), saved, runId, controls); }
      catch (IOException failure) { throw new IllegalStateException("SCOPED_LIVE_SOURCE_READ_FAILED", failure); }
    }
    if (plan.scopedRelations()) {
      try {
        var prepared = prepareScopedRelations(configuration, stores, plan, object(execution, "scopedRelationInput"));
        if (!sameCanonical(prepared.verified().binding(), object(execution, "scopedRelationBinding"))) throw invalid();
        var publication = new OntologyCatalogPublisher(stores.outputModules(), stores.evidenceSteps(), stores.outputModules(), controls)
            .publishScopedRelations(runId, controls, prepared.verified(),
                RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId).request()
                    .ontologyInputs().modelExecutionConfigurationRef());
        OntologyRunOutput inherited = prepared.verified().originalOutput();
        return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null,
            publication.checkpoint(), inherited.evidencePublication(), inherited.sourceBasis(), inherited.manifestFingerprint(),
            inherited.executionComplete(), inherited.contractComplete(), inherited.requiredScopeComplete(), inherited.semanticReviewState());
      } catch (IOException failure) { throw new IllegalStateException("SCOPED_RELATION_SOURCE_READ_FAILED", failure); }
    }
    if (plan.reviewedCompositions()) {
      try {
        var prepared = prepareReviewedCompositions(configuration, stores, plan, object(execution, "compositionInput"));
        if (!sameCanonical(prepared.verified().binding(), object(execution, "compositionBinding"))) throw invalid();
        var publication = new OntologyCatalogPublisher(stores.outputModules(), stores.evidenceSteps(), stores.outputModules(), controls)
            .publishReviewedCompositions(runId, controls, prepared.verified(),
                RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId).request()
                    .ontologyInputs().modelExecutionConfigurationRef());
        OntologyRunOutput inherited = prepared.verified().originalOutput();
        return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null,
            publication.checkpoint(), inherited.evidencePublication(), inherited.sourceBasis(), inherited.manifestFingerprint(),
            inherited.executionComplete(), inherited.contractComplete(), inherited.requiredScopeComplete(), inherited.semanticReviewState());
      } catch (IOException failure) { throw new IllegalStateException("REVIEWED_COMPOSITION_SOURCE_READ_FAILED", failure); }
    }
    if (plan.currentRecordCorrection()) {
      try {
        return executeCurrentRecordCorrection(configuration, stores, plan, execution, saved, runId, controls);
      } catch (IOException unavailable) { throw invalid(); }
    }
    if (plan.profile() == SeparatedBusinessProfile.SEAL_SEMANTIC_HANDOFF) {
      try {
        return sealSeparatedBusiness(configuration, stores, plan, execution, saved, current, runId, controls);
      } catch (IOException failure) {
        throw invalid();
      }
    }
    if (plan.compactReadiness()) {
      var context = org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadiness.open(
          separatedCurrentViewStore(configuration, stores, plan, null),
          plan.semanticHandoffCheckpoint(), plan.baseViewCheckpoint());
      Prepared inherited = new Prepared(context.sourceInputs(), context.sourceBasis(), null, controls,
          JsonNodeFactory.instance.objectNode(), null, null, null);
      OntologyRunInputs ownerInputs = saved.request().ontologyInputs();
      OntologyRunOutput original = context.originalOutput();
      if (!context.sourceBasis().equals(saved.request().selectedSourceBasis())
          || !ownerInputs.equals(inherited.inputs(ownerInputs.modelExecutionConfigurationRef()))
          || current.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
          || !current.executionComplete()
          || current.contractComplete() != original.contractComplete()
          || current.requiredScopeComplete() != original.requiredScopeComplete()
          || !current.semanticReviewState().equals(original.semanticReviewState())
          || !sameCanonical(compactReadinessBinding(context, plan), object(execution, "compactBinding"))) throw invalid();
      var publication = new org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher(
          stores.outputModules(), stores.evidenceSteps(), stores.outputModules(), controls)
          .publishCurrentBusinessView(runId, controls, context, plan.sha256());
      return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null,
          publication.checkpoint(), current.evidencePublication(), context.sourceBasis(),
          current.manifestFingerprint(), true, original.contractComplete(),
          original.requiredScopeComplete(), original.semanticReviewState());
    }
    if (plan.scopedReference()) {
      var base = new OntologyArtifactReader(separatedCurrentViewStore(configuration, stores, plan, null), stores.evidenceSteps())
          .reopenCurrentBusinessView(checkpoint);
      if (!base.sourceBasis().equals(saved.request().selectedSourceBasis())
          || !base.sourceInputs().evidenceInput().step05Reference().equals(current.evidencePublication())
          || !base.sourceInputs().manifestFingerprint().equals(current.manifestFingerprint())) throw invalid();
      ObjectNode evidence = object(execution,"scopedReferenceEvidence");
      var view = OntologyBusinessViewImport.deriveScopedReferenceBusinessView(base,evidence);
      var publication = new org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher(
          stores.outputModules(),stores.evidenceSteps(),stores.outputModules(),controls).publishCurrentBusinessView(runId,controls,view);
      OntologyRunOutput original = base.originalOutput();
      return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,null,publication.checkpoint(),
          current.evidencePublication(),base.sourceBasis(),current.manifestFingerprint(),true,
          original.contractComplete(),original.requiredScopeComplete(),original.semanticReviewState());
    }
    ObjectNode adoption = null;
    if (plan.adoptionPlan() != null) {
      adoption = readSeparatedAdoptionPlan(plan.adoptionPlan());
      if (!sameCanonical(adoption, object(execution, "adoptionPlan"))
          || !plan.adoptionPlan().sha256().equals(text(execution, "adoptionPlanSha256")))
        throw invalid();
    }
    var reader = new OntologyArtifactReader(
        separatedCurrentViewStore(configuration, stores, plan, null), stores.evidenceSteps());
    var handoff = reader.reopenSemanticHandoff(checkpoint);
    OntologyRunInputs handoffInputs = handoff.sourceInputs();
    OntologyRunInputs ownerInputs = saved.request().ontologyInputs();
    Prepared inherited = new Prepared(handoffInputs, handoff.sourceBasis(), null, controls,
        JsonNodeFactory.instance.objectNode(), null, null, null);
    if (!checkpoint.equals(handoff.checkpoint())
        || !handoff.sourceBasis().equals(saved.request().selectedSourceBasis())
        || !ownerInputs.equals(inherited.inputs(ownerInputs.modelExecutionConfigurationRef()))) throw invalid();
    OntologyRunOutput original = handoff.originalOutput();
    if (current.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !current.executionComplete()
        || current.contractComplete() != original.contractComplete()
        || current.requiredScopeComplete() != original.requiredScopeComplete()
        || !current.semanticReviewState().equals(original.semanticReviewState())) throw invalid();
    var view = adoption == null
        ? OntologyBusinessViewImport.deriveCurrentBusinessView(handoff)
        : "ontology-refinement-plan-v14".equals(plan.document().path("schemaVersion").asText()) ? OntologyBusinessViewImport.deriveCompatibleReviewedSourceBusinessView(handoff, adoption)
        : "ontology-refinement-plan-v13".equals(plan.document().path("schemaVersion").asText()) ? OntologyBusinessViewImport.deriveScopedSourceBusinessView(handoff, adoption)
        : "ontology-refinement-plan-v12".equals(plan.document().path("schemaVersion").asText()) ? OntologyBusinessViewImport.deriveIndependentSourceBusinessView(handoff, adoption)
        : protectedCorrespondence ? OntologyBusinessViewImport.deriveProtectedCorrespondenceBusinessView(handoff, adoption)
        : resolveSemantics ? OntologyBusinessViewImport.deriveResolvedSemanticBusinessView(handoff, adoption)
        : completeSemantics ? OntologyBusinessViewImport.deriveSemanticCurrentBusinessView(handoff, adoption)
        : OntologyBusinessViewImport.deriveCurrentBusinessView(handoff, adoption);
    var publication = new org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher(
        stores.outputModules(), stores.evidenceSteps(), stores.outputModules(), controls)
        .publishCurrentBusinessView(runId, controls, view);
    return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
        null, publication.checkpoint(), ownerInputs.evidenceInput().step05Reference(),
        handoff.sourceBasis(), ownerInputs.manifestFingerprint(), true, original.contractComplete(),
        original.requiredScopeComplete(), original.semanticReviewState());
  }

  private static OntologyRunOutput sealSeparatedBusiness(
      Configuration configuration, OpenedStores stores, SeparatedBusinessPlan plan, ObjectNode execution,
      PersistedAnalysisRunRequest saved, OntologyRunOutput currentOutput,
      AnalysisRunId runId, ArtifactControls controls) throws IOException {
    SealingSources sources = reopenSealingSources(configuration, stores, plan, execution, saved, currentOutput);
    if (!sameCanonical(sources.reviewed().reviewedViewPlan(), sources.reviewedLineage().reviewedViewPlan())) throw invalid();
    AnalysisRunRequest request = saved.request();
    ObjectNode verifiedScope = object(object(sources.currentFrozen().document(), "refinementExecution"), "verifiedScope");
    Path configuredJournal = configuration.journalDirectory().toRealPath();
    Path sourceJournal = Path.of(text(object(object(sources.currentFrozen().document(), "normalizedConfig"), "paths"),
        "journalDirectory")).toRealPath();
    if (!configuredJournal.equals(sourceJournal)) throw invalid();
    ObjectNode correspondence = sources.correspondence();
    ObjectNode basis = OntologyPublicationSupport.metadataNode(request.selectedSourceBasis());
    ObjectNode archive = sources.archive();
    String basisSha = sha256(CANONICAL.encodeCanonical(
        OntologyRuntimeCodec.encodeSelectedSourceBasis(request.selectedSourceBasis())).copyToByteArray());
    ObjectNode ledger = verifySealBudgetLedger(configuredJournal, verifiedScope, basisSha,
        saved.analysisRun().runId(), text(correspondence, "physicalRequestKey"), sources.stableIdentities());
    ObjectNode provenance = JsonNodeFactory.instance.objectNode();
    provenance.put("schemaVersion", "ontology-seal-provenance-v1");
    ObjectNode actual = provenance.putObject("actualRun");
    actual.put("runId", saved.analysisRun().runId().value());
    actual.set("requestRef", referenceNode(new ArtifactReference(
        saved.analysisRun().analysisRunRequestReference().analysisRunRequestId(),
        saved.analysisRun().analysisRunRequestReference().sha256())));
    actual.set("request", ONTOLOGY_CODEC.requestJson(request));
    actual.set("currentCheckpoint", OntologyPublicationSupport.metadataNode(plan.currentCheckpoint()));
    actual.set("currentOutput", OntologyPublicationSupport.metadataNode(currentOutput));
    actual.set("sourceBasis", basis);
    actual.set("scope", object(object(sources.current().semanticProjection(), "effectiveOverlay"), "scope").deepCopy());
    actual.put("lifecycleState", saved.analysisRun().lifecycleState().name());
    provenance.set("correspondenceReview", correspondence);
    provenance.set("archiveInventory", archive);
    provenance.set("budgetLedger", ledger);
    var handoff = OntologyBusinessViewImport.sealSemanticHandoff(sources.reviewed(), sources.current(),
        request.ontologyInputs(), new VerifiedSealProvenance(provenance));
    var publication = new org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher(
        stores.outputModules(), stores.evidenceSteps(), stores.outputModules(), controls)
        .publishSemanticHandoff(runId, controls, handoff);
    OntologyRunOutput original = sources.current().originalOutput();
    return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
        null, publication.checkpoint(), request.ontologyInputs().evidenceInput().step05Reference(),
        request.selectedSourceBasis(), request.ontologyInputs().manifestFingerprint(), true,
        original.contractComplete(), original.requiredScopeComplete(), original.semanticReviewState());
  }

  /** Uses the owner's frozen registry for sealing or the single declared handoff dependency. */
  /** Routes selected immutable publications without decoding their complete frozen task graph. */
  private static final class CurrentRecordPublicationStore implements CanonicalModuleArtifactStore {
    private final Configuration configuration;
    private final OpenedStores stores;
    private final SelectedSourceBasis basis;
    private final Map<AnalysisRunId, CanonicalModuleArtifactStore> routes = new LinkedHashMap<>();
    private final Map<AnalysisRunId, OntologyFrozenSourceRouting.Metadata> metadata = new LinkedHashMap<>();
    private final Map<ModulePublicationReference, org.sourceanalysis.app.artifact.ModuleReceipt> receipts = new LinkedHashMap<>();

    CurrentRecordPublicationStore(Configuration configuration, OpenedStores stores, SelectedSourceBasis basis) {
      this.configuration = configuration;
      this.stores = stores;
      this.basis = basis;
    }

    private CanonicalModuleArtifactStore select(ModulePublicationReference reference) {
      AnalysisRunId runId = reference.address().runId();
      return routes.computeIfAbsent(runId, selectedRun -> {
        var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), selectedRun);
        if (saved.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
            || !basis.equals(saved.request().selectedSourceBasis())) throw invalid();
        var selected = OntologyFrozenSourceRouting.read(configuration.journalDirectory(),
            saved.request().ontologyInputs().modelExecutionConfigurationRef());
        if (!sameCanonical(selected.sourceBasis(), sourceBasisNode(basis))) throw invalid();
        var policies = loadRegistry(selected.outputRegistryFile());
        ArtifactReference actual = new ArtifactReference(policies.reference().artifactId(), policies.reference().sha256());
        if (!actual.equals(selected.outputRegistryRef())) throw invalid();
        metadata.put(selectedRun, selected);
        return new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, policies, STORE_LIMITS);
      });
    }

    @Override public org.sourceanalysis.app.artifact.InstalledModulePublication install(
        org.sourceanalysis.app.artifact.ModuleInstallRequest request) { throw invalid(); }

    @Override public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy resolveArtifactPolicy(
        org.sourceanalysis.app.artifact.ArtifactPolicyKey key) {
      org.sourceanalysis.app.artifact.CanonicalArtifactPolicy found = null;
      List<CanonicalModuleArtifactStore> candidates = new ArrayList<>();
      candidates.add(stores.outputModules());
      candidates.addAll(routes.values());
      for (var route : candidates) {
        org.sourceanalysis.app.artifact.CanonicalArtifactPolicy selected;
        try { selected = route.resolveArtifactPolicy(key); }
        catch (org.sourceanalysis.app.artifact.ArtifactStoreException absent) {
          if ("ARTIFACT_POLICY_NOT_FOUND".equals(absent.getMessage())) continue;
          throw absent;
        }
        if (found != null && !found.equals(selected)) throw invalid();
        found = selected;
      }
      if (found == null) throw new org.sourceanalysis.app.artifact.ArtifactStoreException("ARTIFACT_POLICY_NOT_FOUND");
      return found;
    }

    @Override public org.sourceanalysis.app.artifact.ReopenedModulePublication reopen(ModulePublicationReference reference) {
      var result = select(reference).reopen(reference);
      remember(reference, result.receipt());
      return result;
    }

    @Override public PublicationBytesVerification verifyPublicationBytes(ModulePublicationReference reference, Set<String> files) {
      var result = select(reference).verifyPublicationBytes(reference, files);
      remember(reference, result.receipt());
      return result;
    }

    @Override public VerifiedPublicationBytes readVerifiedPublicationBytes(ModulePublicationReference reference, Set<String> files) {
      var result = select(reference).readVerifiedPublicationBytes(reference, files);
      remember(reference, result.receipt());
      return result;
    }

    @Override public <T> VerifiedPayloadVisits<T> visitVerifiedPayloads(ModulePublicationReference reference,
        Set<String> files, PayloadStreamVisitor<T> visitor) {
      var result = select(reference).visitVerifiedPayloads(reference, files, visitor);
      remember(reference, result.receipt());
      return result;
    }

    private void remember(ModulePublicationReference reference, org.sourceanalysis.app.artifact.ModuleReceipt receipt) {
      var previous = receipts.putIfAbsent(reference, receipt);
      if (previous != null && !previous.equals(receipt)) throw invalid();
    }

    List<ArtifactReference> upstreamFor(List<ModulePublicationReference> references) {
      Map<String, ArtifactReference> result = new LinkedHashMap<>();
      for (var reference : references) {
        var receipt = receipts.get(reference);
        if (receipt == null) throw invalid();
        for (var descriptor : receipt.payloadArtifacts()) addNativeUpstream(result, descriptor);
        for (var source : receipt.upstreamArtifacts()) {
          var previous = result.putIfAbsent(source.artifactId().value(), source);
          if (previous != null && !previous.equals(source)) throw invalid();
        }
      }
      return result.values().stream().sorted(java.util.Comparator.comparing(
          (ArtifactReference ref) -> ref.artifactId().value()).thenComparing(ref -> ref.sha256().value())).toList();
    }

    OntologyFrozenSourceRouting.ScopedReadingMetadata readingMetadata() {
      OntologyFrozenSourceRouting.ScopedReadingMetadata found = null;
      for (var selected : metadata.values()) {
        var value = selected.scopedReading();
        if (value.isEmpty()) continue;
        if (found != null && (!found.originalJournalDirectory().equals(value.get().originalJournalDirectory())
            || !sameCanonical(found.budget(), value.get().budget())
            || !CANONICAL.encodeCanonical(found.scopeReceiptEntryIds())
                .equals(CANONICAL.encodeCanonical(value.get().scopeReceiptEntryIds())))) throw invalid();
        found = value.get();
      }
      if (found == null) throw invalid();
      return found;
    }
  }

  private static CanonicalModuleArtifactStore sealHistoricalOutputStore(
      OpenedStores stores, FrozenConfiguration frozen) throws IOException {
    return new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, frozenOutputRegistry(frozen), STORE_LIMITS);
  }

  private static CanonicalArtifactPolicyRegistry frozenOutputRegistry(FrozenConfiguration frozen) throws IOException {
    String output = text(object(object(frozen.document(), "normalizedConfig"), "policies"), "output");
    byte[] bytes = readBytes(canonicalFile(output));
    CanonicalArtifactPolicyRegistry registry =
        CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(bytes), CANONICAL);
    ArtifactReference ref = new ArtifactReference(registry.reference().artifactId(), registry.reference().sha256());
    if (!sameCanonical(referenceNode(ref), object(object(frozen.document(), "outputControls"), "artifactPolicyRegistryRef")))
      throw invalid();
    return registry;
  }

  /** Routes only the declared handoff and optional new view with their respective frozen policies. */
  private static CanonicalModuleArtifactStore separatedCurrentViewStore(
      Configuration configuration, OpenedStores stores, SeparatedBusinessPlan plan,
      ModulePublicationReference viewCheckpoint) {
    if (plan.scopedReference()) {
      try {
        var owner = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(),plan.baseViewCheckpoint().address().runId());
        var frozen = reopenFrozen(configuration,owner.request().ontologyInputs().modelExecutionConfigurationRef());
        if (frozen.kind() != FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW) throw invalid();
        ObjectNode originalPlan = object(object(frozen.document(),"refinementExecution"),"plan");
        SeparatedBusinessPlan basePlan = SeparatedBusinessPlan.parse(null,CANONICAL.encodeCanonical(originalPlan).copyToByteArray());
        CanonicalModuleArtifactStore dependencies = separatedCurrentViewStore(configuration,stores,basePlan,plan.baseViewCheckpoint());
        return new CanonicalModuleArtifactStore() {
          @Override public org.sourceanalysis.app.artifact.InstalledModulePublication install(org.sourceanalysis.app.artifact.ModuleInstallRequest request) { throw invalid(); }
          @Override public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy resolveArtifactPolicy(org.sourceanalysis.app.artifact.ArtifactPolicyKey key) { return stores.outputModules().resolveArtifactPolicy(key); }
          @Override public org.sourceanalysis.app.artifact.ReopenedModulePublication reopen(ModulePublicationReference reference) {
            if (viewCheckpoint != null && viewCheckpoint.equals(reference)) return stores.outputModules().reopen(reference);
            return dependencies.reopen(reference);
          }
        };
      } catch (IOException failure) { throw invalid(); }
    }
    if (plan.adoptionPlan() == null && !plan.compactReadiness()) return stores.outputModules();
    try {
      ModulePublicationReference sourceCheckpoint = plan.semanticHandoffCheckpoint();
      var owner = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
          stores.store(), sourceCheckpoint.address().runId());
      var ownerOutput = RunStoreBootstrap.reopenAnalysisRunOutput(
          stores.store(), sourceCheckpoint.address().runId())
          .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
      if (owner.analysisRun().lifecycleState()
              != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
          || owner.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || ownerOutput == null || !sourceCheckpoint.equals(ownerOutput.catalogCheckpoint())
          || !owner.request().selectedSourceBasis().equals(ownerOutput.sourceBasis())
          || !owner.request().ontologyInputs().evidenceInput().step05Reference()
              .equals(ownerOutput.evidencePublication())
          || !owner.request().ontologyInputs().manifestFingerprint().equals(ownerOutput.manifestFingerprint())
          || (viewCheckpoint != null && viewCheckpoint.equals(sourceCheckpoint))) throw invalid();
      FrozenConfiguration ownerFrozen = reopenFrozen(
          configuration, owner.request().ontologyInputs().modelExecutionConfigurationRef());
      if (ownerFrozen.kind() != FrozenConfigurationKind.SEPARATED_HANDOFF_OR_VIEW) throw invalid();
      CanonicalModuleArtifactStore sourceModules = sealHistoricalOutputStore(stores, ownerFrozen);
      return new CanonicalModuleArtifactStore() {
        @Override public org.sourceanalysis.app.artifact.InstalledModulePublication install(
            org.sourceanalysis.app.artifact.ModuleInstallRequest request) {
          return stores.outputModules().install(request);
        }
        @Override public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy resolveArtifactPolicy(
            org.sourceanalysis.app.artifact.ArtifactPolicyKey key) {
          return stores.outputModules().resolveArtifactPolicy(key);
        }
        @Override public CanonicalModuleArtifactStore.VerifiedPublicationBytes readVerifiedPublicationBytes(
            ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
          if (plan.compactReadiness() && sourceCheckpoint.equals(reference))
            return sourceModules.readVerifiedPublicationBytes(reference, selectedPayloadFileNames);
          throw invalid();
        }
        @Override public org.sourceanalysis.app.artifact.ReopenedModulePublication reopen(
            ModulePublicationReference reference) {
          if (sourceCheckpoint.equals(reference)) return sourceModules.reopen(reference);
          if (plan.compactReadiness() && plan.baseViewCheckpoint().equals(reference))
            return stores.outputModules().reopen(reference);
          if (viewCheckpoint != null && viewCheckpoint.equals(reference))
            return stores.outputModules().reopen(reference);
          throw invalid();
        }
      };
    } catch (IOException failure) { throw invalid(); }
  }

  private record SealingSources(
      OntologyArtifactReader.VerifiedCurrentSemanticState current,
      OntologyBusinessViewImport.VerifiedBusinessView reviewed,
      OntologyArtifactReader.VerifiedBusinessViewLineage reviewedLineage,
      FrozenConfiguration currentFrozen,
      ObjectNode archive,
      ObjectNode correspondence,
      List<String> stableIdentities) {}

  private record SealingControls(
      AnalysisRunRequest request,
      AnalysisRunRequest reviewedRequest,
      FrozenConfiguration currentFrozen,
      ObjectNode currentPlan,
      OntologyRecordCorrectionPolicy policy,
      Path reviewedJournal,
      ObjectNode reviewedPlan,
      CanonicalModuleArtifactStore reviewedBase,
      CanonicalModuleArtifactStore reviewedOutputModules,
      CanonicalModuleArtifactStore currentOutputModules,
      ObjectNode archive,
      ObjectNode correspondence) {}

  /** Compares the declared scope, without treating different physical runs as identical. */
  private static boolean sameLogicalScopeSelection(
      OntologyRunInputs.ScopedSelection left, OntologyRunInputs.ScopedSelection right) {
    if (left == null || right == null
        || !left.mode().equals(right.mode())
        || !left.receiptSha256().equals(right.receiptSha256())
        || !java.util.Objects.equals(left.readingKind(), right.readingKind())) return false;
    Map<List<String>, Integer> leftCounts = new LinkedHashMap<>();
    Map<List<String>, Integer> rightCounts = new LinkedHashMap<>();
    for (var prerequisite : left.prerequisiteRuns()) {
      leftCounts.merge(List.of(prerequisite.sourceKey(), prerequisite.useManifestSha256(),
          prerequisite.outcomeTaskRefsSha256()), 1, Integer::sum);
    }
    for (var prerequisite : right.prerequisiteRuns()) {
      rightCounts.merge(List.of(prerequisite.sourceKey(), prerequisite.useManifestSha256(),
          prerequisite.outcomeTaskRefsSha256()), 1, Integer::sum);
    }
    return leftCounts.equals(rightCounts);
  }

  private static SealingSources reopenSealingSources(
      Configuration configuration, OpenedStores stores, SeparatedBusinessPlan plan, ObjectNode execution,
      PersistedAnalysisRunRequest saved, OntologyRunOutput currentOutput) throws IOException {
    SealingControls controls = prepareSealingControls(configuration, stores, plan, execution, saved, currentOutput);
    AnalysisRunRequest request = controls.request();
    AnalysisRunRequest reviewedRequest = controls.reviewedRequest();
    FrozenConfiguration frozen = controls.currentFrozen();
    ObjectNode currentPlan = controls.currentPlan();
    OntologyRecordCorrectionPolicy policy = controls.policy();
    ProtectedReplayContext replay = new ProtectedReplayContext();
    ProtectedOriginalParent origin = protectedOrigin(configuration, stores,
        policy.targets().get(0).originalBuildReceipt().priorV5Checkpoint(), replay);
    var currentAddress = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) plan.currentCheckpoint().address();
    var verifier = new ConfiguredByTargetCorrectionVerifier(receipt -> {
      if (!currentAddress.runId().value().equals(receipt.path("patchRunId").asText())) throw invalid();
      try { return verifyProtectedByTarget(configuration, stores, currentPlan, receipt, replay); }
      catch (IOException failure) { throw invalid(); }
    });
    var currentReader = new OntologyArtifactReader(controls.currentOutputModules(),
        stores.evidenceSteps(), origin.sourceModules(), refinementSourceReader(stores), null, verifier);
    var current = currentReader.reopenCurrentSemanticState(plan.currentCheckpoint(), currentOutput);

    var lineage = new OntologyArtifactReader(controls.reviewedOutputModules(),
        stores.evidenceSteps(), controls.reviewedBase(), refinementSourceReader(stores))
        .reopenBusinessViewLineage(plan.reviewedCheckpoint());
    ObjectNode reviewedPlan = controls.reviewedPlan();
    ModulePublicationReference parent = OntologyPublicationSupport.metadataModuleReference(object(reviewedPlan, "baseCatalogCheckpoint"));
    ObjectNode scopeNode = object(reviewedPlan, "scope");
    var scope = new OntologyRefinementInput.Scope(text(scopeNode, "fingerprint"), strictSortedStrings(array(scopeNode, "taskRefs")));
    ObjectNode budgetNode = object(reviewedPlan, "budget");
    var budget = new OntologyRefinementInput.Budget(text(reviewedPlan, "planId"),
        positiveInt(budgetNode, "maxStarts"), positiveInt(budgetNode, "maxConcurrency"), 0);
    var parentAddress = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) parent.address();
    var imported = OntologyBusinessViewImport.open(plan.retainedRecipe().file(), plan.retainedRecipe().sha256(),
        new OntologyCheckpointReader(controls.reviewedBase(), stores.evidenceSteps()), parent,
        refinementSourceReader(stores), request.selectedSourceBasis(), scope, budget,
        new PrivateModelJobResultStore(controls.reviewedJournal(), parentAddress.runId(), "ontology-refinement"),
        reviewedRequest.ontologyInputs().scopeSelection().readingKind());
    if (!sameCanonical(imported.derivedView(), lineage.derivedView())) throw invalid();
    return new SealingSources(current, imported, lineage, frozen, controls.archive(), controls.correspondence(), List.copyOf(replay.stableIdentities));
  }

  /** Checks only immutable controls before reopening either historical semantic chain. */
  private static SealingControls prepareSealingControls(
      Configuration configuration, OpenedStores stores, SeparatedBusinessPlan plan, ObjectNode execution,
      PersistedAnalysisRunRequest saved, OntologyRunOutput currentOutput) throws IOException {
    AnalysisRunRequest request = saved.request();
    var currentAddress = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) plan.currentCheckpoint().address();
    if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || !currentAddress.runId().equals(saved.analysisRun().runId())
        || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !sameCanonical(ONTOLOGY_CODEC.requestJson(request), object(execution, "sourceRequest"))
        || !referenceNode(new ArtifactReference(saved.analysisRun().analysisRunRequestReference().analysisRunRequestId(),
            saved.analysisRun().analysisRunRequestReference().sha256())).equals(object(execution, "sourceRequestReference"))
        || currentOutput == null || currentOutput.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !plan.currentCheckpoint().equals(currentOutput.catalogCheckpoint())
        || !request.selectedSourceBasis().equals(currentOutput.sourceBasis())
        || !request.ontologyInputs().evidenceInput().step05Reference().equals(currentOutput.evidencePublication())
        || !request.ontologyInputs().manifestFingerprint().equals(currentOutput.manifestFingerprint())) throw invalid();
    var reviewedAddress = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) plan.reviewedCheckpoint().address();
    var reviewedSaved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), reviewedAddress.runId());
    AnalysisRunRequest reviewedRequest = reviewedSaved.request();
    if (reviewedSaved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || reviewedRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !request.selectedSourceBasis().equals(reviewedRequest.selectedSourceBasis())
        || !sameLogicalScopeSelection(request.ontologyInputs().scopeSelection(), reviewedRequest.ontologyInputs().scopeSelection())
        || !request.ontologyInputs().selectedTaskRefs().equals(reviewedRequest.ontologyInputs().selectedTaskRefs())
        || !request.ontologyInputs().evidenceInput().equals(reviewedRequest.ontologyInputs().evidenceInput())
        || !request.ontologyInputs().manifestFingerprint().equals(reviewedRequest.ontologyInputs().manifestFingerprint())) throw invalid();
    OntologyRunOutput reviewedOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), reviewedAddress.runId())
        .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
    if (reviewedOutput == null || reviewedOutput.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !plan.reviewedCheckpoint().equals(reviewedOutput.catalogCheckpoint())
        || !reviewedRequest.selectedSourceBasis().equals(reviewedOutput.sourceBasis())
        || !reviewedRequest.ontologyInputs().evidenceInput().step05Reference().equals(reviewedOutput.evidencePublication())
        || !reviewedRequest.ontologyInputs().manifestFingerprint().equals(reviewedOutput.manifestFingerprint())) throw invalid();
    ObjectNode archive = verifyArchiveConservation(plan.archiveInventory().file(), plan.archiveInventory().sha256(),
        OntologyPublicationSupport.metadataNode(request.selectedSourceBasis()));
    Path reviewedJournal = locateRegisteredFrozenJournal(plan.archiveInventory().file(), plan.archiveInventory().sha256(),
        reviewedRequest.ontologyInputs().modelExecutionConfigurationRef());
    FrozenConfiguration reviewedFrozen = reopenFrozen(reviewedJournal,
        reviewedRequest.ontologyInputs().modelExecutionConfigurationRef());
    if (reviewedFrozen.kind() != FrozenConfigurationKind.REVIEWED_SCOPED_BUSINESS_VIEW) throw invalid();
    ObjectNode reviewedNormalized = object(reviewedFrozen.document(), "normalizedConfig");
    ObjectNode reviewedPaths = object(reviewedNormalized, "paths");
    if (!reviewedJournal.equals(Path.of(text(reviewedPaths, "journalDirectory")).toRealPath())
        || !configuration.runStore().toRealPath().equals(Path.of(text(reviewedPaths, "runStore")).toRealPath())
        || !configuration.preparedSourceArchive().toRealPath().equals(Path.of(text(reviewedPaths, "preparedSourceArchive")).toRealPath())
        || !sameCanonical(object(reviewedFrozen.document(), "sourceBasis"), sourceBasisNode(reviewedRequest.selectedSourceBasis()))
        || !reviewedRequest.ontologyInputs().manifestFingerprint().equals(text(object(reviewedFrozen.document(), "manifest"), "fingerprint"))
        || !reviewedRequest.ontologyInputs().selectedTaskRefs().equals(Set.copyOf(
            strictSortedStrings(array(object(reviewedFrozen.document(), "selectedScope"), "taskRefs"))))) throw invalid();
    ObjectNode reviewedPolicies = object(reviewedNormalized, "policies");
    if (!loadRegistry(canonicalFile(text(reviewedPolicies, "sourcePreparation"))).reference().equals(stores.sourcePolicies().reference())
        || !loadRegistry(canonicalFile(text(reviewedPolicies, "evidence"))).reference().equals(stores.evidencePolicies().reference())
        || !loadRegistry(canonicalFile(text(reviewedPolicies, "technical"))).reference().equals(stores.technicalPolicies().reference())) throw invalid();
    ObjectNode reviewedExecution = object(reviewedFrozen.document(), "refinementExecution");
    ObjectNode reviewedPlan = object(reviewedExecution, "plan");
    if (!isReviewedScopedBusinessViewPlan(reviewedPlan)) throw invalid();
    CanonicalModuleArtifactStore reviewedBase = reopenFrozenBaseOutputModules(reviewedJournal, stores,
        object(reviewedExecution, "baseOutputPolicy"));
    CanonicalModuleArtifactStore reviewedOutputModules = sealHistoricalOutputStore(stores, reviewedFrozen);
    Path retainedRecipe = plan.retainedRecipe().file();
    verifyArchiveMember(retainedRecipe, Files.size(retainedRecipe), plan.retainedRecipe().sha256());
    FrozenConfiguration frozen = reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
    if (frozen.kind() != FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION || request.ontologyInputs().scopeSelection() == null)
      throw invalid();
    CanonicalModuleArtifactStore currentOutputModules = sealHistoricalOutputStore(stores, frozen);
    Path configuredJournal = configuration.journalDirectory().toRealPath();
    if (!configuredJournal.equals(Path.of(text(object(object(frozen.document(), "normalizedConfig"), "paths"),
        "journalDirectory")).toRealPath())) throw invalid();
    ObjectNode verifiedScope = object(object(frozen.document(), "refinementExecution"), "verifiedScope");
    var review = plan.correspondenceReview();
    ObjectNode correspondence = verifySavedSemanticReview(configuredJournal,
        AnalysisRunId.parse("analysis-run:" + review.runId()), review.taskKey(), review.outcomeSha256(),
        text(verifiedScope, "cohortId"));
    String basisSha = sha256(CANONICAL.encodeCanonical(
        OntologyRuntimeCodec.encodeSelectedSourceBasis(request.selectedSourceBasis())).copyToByteArray());
    if (!basisSha.equals(text(verifiedScope, "sourceBasisSha256"))) throw invalid();
    ObjectNode budgetDeclaration = JsonNodeFactory.instance.objectNode();
    for (String field : List.of("cohortId", "sourceBasisSha256", "completeGeneratedEntryIds", "maxStarts", "cohortMaxConcurrency"))
      budgetDeclaration.set(field, verifiedScope.path(field).deepCopy());
    verifyExistingReadingLedger(configuredJournal, saved.analysisRun().runId(), budgetDeclaration,
        text(correspondence, "physicalRequestKey"));
    ObjectNode currentPlan = object(object(frozen.document(), "refinementExecution"), "plan");
    RefinementFileReference policyRef = RefinementFileReference.fromNullable(
        currentPlan.get("protectedByTargetCorrection"), "protected by-target correction");
    if (policyRef == null) throw invalid();
    byte[] policyBytes = readBytes(policyRef.path());
    if (!policyRef.sha256().equals(sha256(policyBytes))) throw invalid();
    JsonNode parsedPolicy = CANONICAL.parseCanonical(ImmutableBytes.copyOf(policyBytes));
    if (!(parsedPolicy instanceof ObjectNode policyWire)) throw invalid();
    OntologyRecordCorrectionPolicy policy = OntologyRecordCorrectionPolicy.reopenProtectedV4(policyWire);
    if (policy.targets().size() != 1 || policy.targets().get(0).originalBuildReceipt() == null) throw invalid();
    return new SealingControls(request, reviewedRequest, frozen, currentPlan, policy, reviewedJournal,
        reviewedPlan, reviewedBase, reviewedOutputModules, currentOutputModules, archive, correspondence);
  }

  /**
   * Completes frozen compatibility before constructing callbacks so they retain only the corpus,
   * controls, and private execution context needed by actual execution.
   */
  private static PersistedOntologyRunExecutor preflightExecutor(
      Configuration configuration,
      OpenedStores stores,
      Target target,
      ModulePublicationReference firstRoundCheckpoint,
      AnalysisRunRequest request,
      OntologyRunInputs savedInputs,
      Path refinementPlan)
      throws IOException {
    FrozenConfiguration savedFrozen =
        reopenFrozen(configuration, savedInputs.modelExecutionConfigurationRef());
    if (isAffectedVersion(savedFrozen.kind()) && target != Target.REFINEMENT) {
      ObjectNode orchestration = object(savedFrozen.document(), "orchestration");
      List<String> affected = strictSortedStrings(array(object(orchestration, "scope"), "affectedTaskRefs"));
      UseTaskManifest manifest = UseTaskManifest.reopen(
          object(object(savedFrozen.document(), "useExecution"), "useManifest"));
      JsonNode kindNode = orchestration.get("readingKind");
      OntologyUseKind kind = kindNode == null || kindNode.isNull() ? null
          : OntologyUseKind.valueOf(kindNode.asText());
      validateAffectedSelection(affected, List.copyOf(savedInputs.selectedTaskRefs()), manifest, target, kind);
    }
    Prepared preflight;
    if ((savedFrozen.kind() == FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW || savedFrozen.kind() == FrozenConfigurationKind.REVIEWED_SCOPED_BUSINESS_VIEW
            || savedFrozen.kind() == FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT || savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION
            || (savedFrozen.kind() == FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION && savedFrozen.document().path("refinementExecution").isObject())
            || savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION)
        && target == Target.REFINEMENT) {
      if (firstRoundCheckpoint != null
          || refinementPlan == null
          || savedInputs.scopeSelection() == null
          || savedFrozen.document().get("refinementExecution").isNull()
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || !savedInputs.equals(request.ontologyInputs())) throw invalid();
      RefinementPlan plan = RefinementPlan.load(refinementPlan);
      if ((savedFrozen.kind() == FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW && !plan.isScopedBusinessView())
          || (savedFrozen.kind() == FrozenConfigurationKind.REVIEWED_SCOPED_BUSINESS_VIEW && !plan.isReviewedScopedBusinessView())
          || (savedFrozen.kind() == FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT && !plan.isNativeRelationReplacement())
          || (savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION && !plan.isProtectedScopedCorrection())
          || (savedFrozen.kind() == FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION && !plan.isCanonicalRelationAdoption())
          || (savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION && !plan.isProtectedTargetCorrection())) throw invalid();
      preflight = plan.isProtectedTargetCorrection() ? prepareProtectedByTarget(configuration, stores, plan)
          : prepareScopedRefinement(configuration, stores, plan);
    } else if (isStandardScopedVersion(savedFrozen.kind())
        || isAffectedVersion(savedFrozen.kind())) {
      if (target == Target.REFINEMENT
          || firstRoundCheckpoint != null
          || refinementPlan != null
          || ((target == Target.SINGLE)
              != (savedInputs.operation() == OntologyRunInputs.Operation.SINGLE))
          || savedInputs.firstRoundCheckpoint() != null
          || savedInputs.scopeSelection() == null
          || !"FRONTEND_REGISTERED".equals(savedInputs.scopeSelection().mode())
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || !savedInputs.equals(request.ontologyInputs())) throw invalid();
      ObjectNode orchestration = object(savedFrozen.document, "orchestration");
      ObjectNode scope = object(orchestration, "scope");
      List<String> oldRefs = strictSortedStrings(array(scope, "explicitLegacyTaskRefs"));
      List<String> configuredSingles =
          selectedTaskRefs(configuration.ontology(), Target.SINGLE, true);
      List<String> configuredPairs =
          selectedTaskRefs(configuration.ontology(), Target.CATALOG, true);
      java.util.TreeSet<String> configuredUnion = new java.util.TreeSet<>(configuredSingles);
      configuredUnion.addAll(configuredPairs);
      if (!(target == Target.SINGLE
              ? oldRefs.equals(configuredSingles)
              : oldRefs.equals(List.copyOf(configuredUnion)) || oldRefs.equals(configuredPairs))
          || !array(orchestration, "prerequisiteRuns")
              .equals(
                  OntologyRuntimeCodec.prerequisiteRunsToJson(
                      savedInputs.scopeSelection().prerequisiteRuns()))
          || !orchestration
              .get("readingKind")
              .equals(
                  savedInputs.scopeSelection().readingKind() == null
                      ? JsonNodeFactory.instance.nullNode()
                      : JsonNodeFactory.instance.textNode(
                          savedInputs.scopeSelection().readingKind().name()))) {
        throw invalid();
      }
      Arguments scopedArguments =
          new Arguments(
              Operation.START,
              target,
              null,
              null,
              null,
              null,
              0,
              true,
              strictSortedStrings(array(scope, "includeEntryIds")),
              positiveInt(object(orchestration, "budget"), "maxStarts"),
              savedInputs.scopeSelection().readingKind(),
              savedInputs.scopeSelection().prerequisiteRuns().stream()
                  .map(OntologyRunInputs.PrerequisiteRun::runId)
                  .toList(),
              false,
              null,
              false,
              isAffectedVersion(savedFrozen.kind())
                  ? strictSortedStrings(array(scope, "affectedTaskRefs")) : List.of(), null);
      preflight =
          prepareScoped(
              configuration,
              stores,
              scopedArguments,
              object(savedFrozen.document, "useExecution"),
              oldRefs, text(object(savedFrozen.document, "orchestration"), "modelProtocol"),
              savedFrozen.kind() == FrozenConfigurationKind.PROJECTED_SCOPED_USE_READING || savedFrozen.kind() == FrozenConfigurationKind.SOURCE_BOUND_FIRST_LAYER_VALIDATION
                  ? org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1 : null,
              savedFrozen.kind() == FrozenConfigurationKind.SOURCE_BOUND_FIRST_LAYER_VALIDATION);
    } else if (savedFrozen.kind() == FrozenConfigurationKind.LEGACY_CATALOG_REFINEMENT
        || savedFrozen.kind() == FrozenConfigurationKind.REVIEWED_SUPPLEMENT_REFINEMENT
        || savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_RECORD_CORRECTION) {
      if (target != Target.REFINEMENT || refinementPlan == null) throw invalid();
      RefinementPlan plan = RefinementPlan.load(refinementPlan);
      if ((savedFrozen.kind() == FrozenConfigurationKind.LEGACY_CATALOG_REFINEMENT) != plan.isLegacyRefinement()
          || (savedFrozen.kind() == FrozenConfigurationKind.REVIEWED_SUPPLEMENT_REFINEMENT) != plan.isReviewedSupplementRefinement()
          || (savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_RECORD_CORRECTION) != plan.isProtectedRecordCorrection()) throw invalid();
      preflight = prepareRefinement(configuration, stores, firstRoundCheckpoint, plan);
    } else {
      if (target == Target.REFINEMENT || refinementPlan != null) throw invalid();
      preflight =
          savedFrozen.kind() == FrozenConfigurationKind.LEGACY_ENTITY_CATALOG_READING
              ? prepareLegacyEntityCatalogReadings(configuration, stores, target, firstRoundCheckpoint)
              : prepareUseTaskReadings(
                  configuration,
                  stores,
                  target,
                  firstRoundCheckpoint,
                  object(savedFrozen.document, "useExecution"));
    }
    if (savedFrozen.kind() == FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION && target != Target.REFINEMENT) {
      var goal = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.parse(
          object(object(savedFrozen.document(), "orchestration"), "nativeReferenceRecordCorrectionGoal"));
      preflight = attachNativeGoal(configuration, stores, preflight, goal);
    }
    ArtifactReference expectedRef =
        requireRepreparedFrozenReference(
            savedFrozen.document, preflight.frozen, savedInputs.modelExecutionConfigurationRef());
    if (!savedInputs.equals(preflight.inputs(expectedRef))
        || !request.selectedSourceBasis().equals(preflight.sourceBasis)) {
      throw invalid();
    }

    if ((isStandardScopedVersion(savedFrozen.kind()) || isAffectedVersion(savedFrozen.kind())) && target == Target.SINGLE) {
      try {
        if (!stores
            .outputPolicies()
            .reference()
            .equals(preflight.outputControls.artifactPolicyRegistryRef())) {
          throw invalid();
        }
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST", configuration.publicationSchema("ontology-use-task-manifest-v2")));
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS", configuration.publicationSchema("ontology-use-round-result-v2")));
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
                    isAffectedVersion(savedFrozen.kind())
                        ? "ontology-use-coverage-v3" : configuration.publicationSchema("ontology-use-coverage-v2")));
      } catch (RuntimeException missingOrInvalidPolicy) {
        throw invalid();
      }
    }

    if ((isStandardScopedVersion(savedFrozen.kind()) || isAffectedVersion(savedFrozen.kind()))
        && target == Target.CATALOG) {
      try {
        if (!stores
            .outputPolicies()
            .reference()
            .equals(preflight.outputControls.artifactPolicyRegistryRef())) {
          throw invalid();
        }
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG", configuration.publicationSchema("ontology-use-catalog-v2")));
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
                    isAffectedVersion(savedFrozen.kind())
                        && object(savedFrozen.document(), "orchestration").path("modelProtocol").asText().matches("ontology-use-(reference|scoped-catalog)-v3-corroboration-v[12]")
                        ? configuration.publicationSchema("ontology-use-round-result-v3") : configuration.publicationSchema("ontology-use-round-result-v2")));
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
                    isAffectedVersion(savedFrozen.kind())
                        ? "ontology-use-coverage-v3" : configuration.publicationSchema("ontology-use-coverage-v2")));
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", configuration.publicationSchema("ontology-use-source-map-v2")));
        stores
            .outputPolicies()
            .resolve(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                    "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION", configuration.publicationSchema("ontology-use-admission-v2")));
      } catch (RuntimeException missingOrInvalidPolicy) {
        throw invalid();
      }
    }

    OntologyEvidenceCorpus preparedCorpus = preflight.corpus;
    ArtifactControls preparedControls = preflight.outputControls;
    OntologyUseExecutionContext preparedUseContext = preflight.useExecutionContext;
    OntologyRefinementExecutionContext preparedRefinementContext =
        preflight.refinementExecutionContext;
    OntologyProfile preparedProfile = savedInputs.profile();
    CanonicalModuleArtifactStore executionModules = savedInputs.scopeSelection() != null
        && preparedRefinementContext == null && !savedInputs.scopeSelection().prerequisiteRuns().isEmpty()
        ? scopedPrerequisiteStore(configuration, stores,
            savedInputs.scopeSelection().prerequisiteRuns().stream().map(OntologyRunInputs.PrerequisiteRun::runId).toList(),
            request.selectedSourceBasis())
        : stores.outputModules();
    ObjectNode expectedUseExecutionIdentity =
        preparedRefinementContext != null
            ? object(object(savedFrozen.document(), "refinementExecution"), "executionBinding")
            : preparedUseContext == null
                ? null
                : (isStandardScopedVersion(savedFrozen.kind()) || isAffectedVersion(savedFrozen.kind()))
                    ? object(object(savedFrozen.document(), "useExecution"), "executionBinding")
                    : preparedUseContext.providerExecutionIdentity();
    return new PersistedOntologyRunExecutor(
        stores.store(),
        frozenInputs -> {
          if (!savedInputs.equals(frozenInputs)) throw invalid();
          if (preparedRefinementContext != null) throw invalid();
          return preparedCorpus;
        },
        executionModules,
        stores.evidenceSteps(),
        runId ->
            modelConfiguration(
                configuration,
                runId,
                preparedProfile,
                expectedUseExecutionIdentity,
                preparedRefinementContext != null || isStandardScopedVersion(savedFrozen.kind())
                    || isAffectedVersion(savedFrozen.kind()),
                (savedFrozen.kind() == FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT || savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION
                    || (savedFrozen.kind() == FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION && preparedRefinementContext != null
                        && target == Target.REFINEMENT)
                    || (preparedRefinementContext == null
                        && (isStandardScopedVersion(savedFrozen.kind())
                            || isAffectedVersion(savedFrozen.kind()))
                        && "fast".equals(text(expectedUseExecutionIdentity, "serviceTier"))))),
        preparedControls,
        preparedUseContext,
        preparedRefinementContext,
        scopedProjectionVerifier(stores.store(), configuration.journalDirectory()));
  }

  private static ArtifactReference requireRepreparedFrozenReference(
      ObjectNode savedFrozen,
      ObjectNode repreparedFrozen,
      ArtifactReference verifiedSavedReference) {
    if (!sameCanonical(savedFrozen, repreparedFrozen)) {
      throw invalid();
    }
    return verifiedSavedReference;
  }

  private static int inspect(Configuration configuration, Arguments arguments, PrintWriter output)
      throws IOException {
    try (OpenedStores stores = OpenedStores.open(configuration)) {
      RepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(
              stores.store(),
              null,
              null,
              new OntologyArtifactReader(stores.outputModules(), stores.evidenceSteps()));
      var inspection = agent.inspect(arguments.runId().value());
      if (arguments.json()) {
        AnalysisRunRequest request =
            RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), arguments.runId())
                .request();
        if (request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS)
          throw invalid();
        SeparatedBusinessPlan explicitPlan = arguments.refinementPlan() == null ? null
            : SeparatedBusinessPlan.load(arguments.refinementPlan());
        if (explicitPlan != null && explicitPlan.evidenceHistory()) {
          FrozenConfiguration frozen = reopenFrozen(configuration,request.ontologyInputs().modelExecutionConfigurationRef());
          ObjectNode execution = object(frozen.document(),"refinementExecution");
          if (frozen.kind()!=FrozenConfigurationKind.ADOPTED_CITATION_HISTORY_MIGRATION || !explicitPlan.sha256().equals(text(execution,"planSha256"))
              || !sameCanonical(explicitPlan.document(),object(execution,"plan"))) throw invalid();
          output.println(evidenceHistorySummary(configuration,SourceAnalysisCliCommandResult.compactBusinessViewJson(
              "inspect",request,inspection.analysisRun(),inspection.output()),inspection.analysisRun(),explicitPlan.sha256()));
        } else if (explicitPlan != null && explicitPlan.scopedLive()) {
          FrozenConfiguration frozen = reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
          ObjectNode execution = object(frozen.document(), "refinementExecution");
          if (frozen.kind() != (explicitPlan.scopedLiveV3() ? FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT : explicitPlan.scopedLiveV2() ? FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW : FrozenConfigurationKind.SCOPED_LIVE_REVIEW) || !explicitPlan.sha256().equals(text(execution, "planSha256"))
              || !sameCanonical(explicitPlan.document(), object(execution, "plan"))) throw invalid();
          output.println(liveSummary(configuration, "inspect", request, inspection.analysisRun(), inspection.output(), explicitPlan.sha256()));
        } else if (explicitPlan != null && explicitPlan.currentRecordCorrection()) {
          FrozenConfiguration frozen = reopenFrozen(configuration,
              request.ontologyInputs().modelExecutionConfigurationRef());
          ObjectNode execution = object(frozen.document(), "refinementExecution");
          if (frozen.kind() != FrozenConfigurationKind.CURRENT_RECORD_CORRECTION
              || !explicitPlan.sha256().equals(text(execution, "planSha256"))
              || !sameCanonical(explicitPlan.document(), object(execution, "plan"))) throw invalid();
          output.println(currentCorrectionSummary(configuration, stores, "inspect", request,
              inspection.analysisRun(), inspection.output(), explicitPlan));
        } else if (explicitPlan == null && request.ontologyInputs().scopeSelection() != null) {
          String summary = SourceAnalysisCliCommandResult.json("inspect", request, inspection.analysisRun(), inspection.output());
          OntologyRunOutput saved = inspection.output() == null ? null : inspection.output().ontologyOutput();
          if (saved != null && saved.catalogCheckpoint() != null
              && inspection.analysisRun().lifecycleState() == org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
              && arguments.runId().equals(saved.catalogCheckpoint().address().runId())
              && request.selectedSourceBasis().equals(saved.sourceBasis())
              && request.ontologyInputs().evidenceInput().step05Reference().equals(saved.evidencePublication())
              && request.ontologyInputs().manifestFingerprint().equals(saved.manifestFingerprint())) {
            String version = stores.outputModules().verifyPublicationBytes(saved.catalogCheckpoint(), Set.of()).receipt().moduleVersion();
            List<String> keys = OntologyArtifactReader.receiptVisibleKeys(version).stream().map(Enum::name).toList();
            summary = SourceAnalysisCliCommandResult.withQueryableKeys(summary, keys, version);
            if ("v32".equals(version) || OntologyCitationLifecycleContract.PRODUCER.equals(version)) {
              var frozen = reopenFrozen(configuration,request.ontologyInputs().modelExecutionConfigurationRef());
              String recipe = OntologyCitationLifecycleContract.recipeForPublicationOwner(
                  version, text(frozen.document(), "schemaVersion"));
              if (OntologyCitationLifecycleContract.recipe(true).equals(recipe))
                summary = evidenceHistorySummary(configuration,summary,inspection.analysisRun(),
                    text(object(frozen.document(),"refinementExecution"),"planSha256"));
            }
          }
          output.println(summary);
        } else output.println(inspectOntologySummary(request, inspection.analysisRun(), inspection.output(),
            arguments.refinementPlan(), () -> {
              try {
                FrozenConfiguration frozen = reopenFrozen(configuration,
                    request.ontologyInputs().modelExecutionConfigurationRef());
                return frozen.document();
              } catch (IOException unavailable) {
                throw invalid();
              }
            }));
      } else {
        output.printf("runId=%s%n", inspection.analysisRun().runId().value());
        output.printf("lifecycleState=%s%n", inspection.analysisRun().lifecycleState());
      }
      return 0;
    }
  }

  private static String inspectOntologySummary(AnalysisRunRequest request,
      AnalysisRunReference run, org.sourceanalysis.app.runtime.AnalysisRunOutput output,
      Path planPath, java.util.function.Supplier<ObjectNode> verifiedFrozen) throws IOException {
    if (planPath == null) return SourceAnalysisCliCommandResult.json("inspect", request, run, output);
    SeparatedBusinessPlan plan = SeparatedBusinessPlan.load(planPath);
    ObjectNode frozen = verifiedFrozen.get();
    String expected = plan.compactReadiness() ? COMPACT_BUSINESS_READINESS_SCHEMA
        : plan.reviewedCompositions() ? REVIEWED_COMPOSITIONS_SCHEMA
        : plan.scopedRepairs() ? SAVED_SCOPED_CORRECTIONS_SCHEMA
        : plan.scopedRelations() ? SAVED_SCOPED_RELATIONS_SCHEMA : null;
    if (expected == null || !expected.equals(text(frozen, "schemaVersion"))) throw invalid();
    ObjectNode execution = object(frozen, "refinementExecution");
    if (!plan.sha256().equals(text(execution, "planSha256"))
        || !sameCanonical(plan.document(), object(execution, "plan"))) throw invalid();
    return SourceAnalysisCliCommandResult.compactBusinessViewJson("inspect", request, run, output);
  }

  private static int artifact(Configuration configuration, Arguments arguments, PrintWriter output)
      throws IOException {
    try (OpenedStores stores = OpenedStores.open(configuration)) {
      ArtifactQuery query =
          new ArtifactQuery(
              arguments.runId().value(),
              arguments.key(),
              null,
              arguments.maxBytes(),
              arguments.taskRef());
      boolean availabilityOnly = false;
      if (arguments.key() == BusinessOutputArtifactKey.ONTOLOGY_TASK_RESULT) {
        AnalysisRunReference run = RunStoreBootstrap.reopenAnalysisRun(stores.store(), arguments.runId());
        availabilityOnly = run.lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
            && RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), arguments.runId()).isEmpty();
      }
      RepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(
              stores.store(),
              null,
              null,
              availabilityOnly ? new OntologyArtifactReader(stores.outputModules(), stores.evidenceSteps())
                  : configuredArtifactReader(configuration, stores, arguments.runId(), arguments.key()));
      ArtifactView view = agent.artifact(query);
      output.print(view.contentUtf8());
      return 0;
    }
  }

  private static org.sourceanalysis.app.runtime.CompletedBusinessArtifactReader
      configuredArtifactReader(
          Configuration configuration,
          OpenedStores stores,
          AnalysisRunId boundRunId,
          BusinessOutputArtifactKey requestedKey)
          throws IOException {
    PersistedAnalysisRunRequest bound = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), boundRunId);
    CanonicalModuleArtifactStore artifactModules = stores.outputModules();
    if (requestedKey == BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT)
      return new OntologyArtifactReader(artifactModules);
    if (bound.request().requestKind() == AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) {
      FrozenConfiguration boundFrozen = reopenFrozen(configuration, bound.request().ontologyInputs().modelExecutionConfigurationRef());
      if (boundFrozen.kind()==FrozenConfigurationKind.ADOPTED_CITATION_HISTORY_MIGRATION) {
        OpenedStores boundStores = stores.withOutputRegistry(frozenOutputRegistry(boundFrozen));
        ObjectNode execution = object(boundFrozen.document(),"refinementExecution");
        SeparatedBusinessPlan plan = SeparatedBusinessPlan.parse(null,
            CANONICAL.encodeCanonical(object(execution,"plan")).copyToByteArray());
        return OntologyArtifactReader.forScopedRelations(boundStores.outputModules(),boundStores.evidenceSteps(),() -> {
          try { return prepareEvidenceHistory(configuration,boundStores,plan,object(execution,"evidenceHistoryBinding")); }
          catch (IOException unavailable) { throw new IllegalStateException("EVIDENCE_HISTORY_EXECUTION_FAILED",unavailable); }
        },bound.request().ontologyInputs().modelExecutionConfigurationRef());
      }
      if (boundFrozen.kind() == FrozenConfigurationKind.SCOPED_LIVE_REVIEW || boundFrozen.kind() == FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW || boundFrozen.kind() == FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT) {
        OpenedStores boundStores = stores.withOutputRegistry(frozenOutputRegistry(boundFrozen));
        ObjectNode execution = object(boundFrozen.document(), "refinementExecution");
        SeparatedBusinessPlan plan = SeparatedBusinessPlan.parse(null,
            CANONICAL.encodeCanonical(object(execution, "plan")).copyToByteArray());
        ObjectNode frozenLive = object(execution, "livePreparation");
        ArtifactReference inputReference = bound.request().ontologyInputs().modelExecutionConfigurationRef();
        return OntologyArtifactReader.forScopedRelations(boundStores.outputModules(), boundStores.evidenceSteps(), () -> {
          try {
            AnalysisRunId baseRun = plan.baseViewCheckpoint().address().runId();
            var base = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(boundStores.store(), baseRun);
            ObjectNode actual = liveFrozenPreparation(configuration, boundStores, plan, base, object(frozenLive, "scopeDeclaration"), object(frozenLive, "providerIdentity"), array(frozenLive, "goals"));
            if (!sameCanonical(actual, frozenLive)) throw invalid();
            var proof = liveBudgetProof(configuration, base.request().ontologyInputs().modelExecutionConfigurationRef(),
                base.request().selectedSourceBasis(), baseRun, object(plan.document(), "readingBudget"));
            var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), boundRunId, "ontology-refinement");
            var shared = journal.bindOntologyReadingBudget(proof.sourceBasisSha256(), proof.completeGeneratedEntryIds(),
                proof.maxStarts(), proof.cohortMaxConcurrency());
            if (!shared.cohortId().equals(proof.cohortId())) throw invalid();
            for (JsonNode value : array(frozenLive, "goals")) if (value.path("stableIdentity").isTextual()) {
              ObjectNode anchor = object((ObjectNode) value, "originalAnchor");
              journal.verifyOntologyNativeRecordCorrectionAnchor(text(anchor, "sourceBasisSha256"), text(anchor, "taskRef"),
                  text(anchor, "category"), text(anchor, "path"), text(anchor, "receiptSha256"), text(anchor, "stableIdentity"));
            }
            ObjectNode report = journal.readActivityReadingPlan("scoped-live-execution").orElseThrow(OntologyConfiguredRuntime::invalid);
            if (!report.path("startAttempts").isIntegralNumber() || !report.path("startAttempts").canConvertToInt()
                || report.path("startAttempts").intValue() < 0
                || report.path("startAttempts").intValue() > positiveInt(object(plan.document(), "readingBudget"), "maxNewStarts")) throw invalid();
            ArrayNode sessions = org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop
                .reopenScopedLiveSessions(journal, boundRunId, array(frozenLive, "goals"), report);
            return verifyLiveNative(configuration, boundStores, plan, frozenLive, boundRunId, sessions, liveStartedTaskRefs(report, journal), journal, shared);
          } catch (IOException failure) { throw new IllegalStateException("SCOPED_LIVE_SOURCE_READ_FAILED", failure); }
        }, inputReference);
      }
      if (boundFrozen.kind() == FrozenConfigurationKind.SAVED_SCOPED_CORRECTIONS || boundFrozen.kind() == FrozenConfigurationKind.SAVED_SCOPED_RELATIONS) {
        OpenedStores boundStores = stores.withOutputRegistry(frozenOutputRegistry(boundFrozen));
        ObjectNode execution = object(boundFrozen.document(), "refinementExecution");
        SeparatedBusinessPlan plan = SeparatedBusinessPlan.parse(null,
            CANONICAL.encodeCanonical(object(execution, "plan")).copyToByteArray());
        ArtifactReference inputReference = bound.request().ontologyInputs().modelExecutionConfigurationRef();
        return OntologyArtifactReader.forScopedRelations(boundStores.outputModules(), boundStores.evidenceSteps(), () -> {
          try {
            var prepared = prepareScopedRelations(configuration, boundStores, plan, object(execution, "scopedRelationInput"));
            if (!sameCanonical(prepared.verified().binding(), object(execution, "scopedRelationBinding"))) throw invalid();
            return prepared.verified();
          } catch (IOException failure) { throw new IllegalStateException("SCOPED_RELATION_SOURCE_READ_FAILED", failure); }
        }, inputReference);
      }
      if (boundFrozen.kind() == FrozenConfigurationKind.REVIEWED_COMPOSITIONS) {
        OpenedStores boundStores = stores.withOutputRegistry(frozenOutputRegistry(boundFrozen));
        ObjectNode execution = object(boundFrozen.document(), "refinementExecution");
        SeparatedBusinessPlan plan = SeparatedBusinessPlan.parse(null,
            CANONICAL.encodeCanonical(object(execution, "plan")).copyToByteArray());
        ArtifactReference inputReference = bound.request().ontologyInputs().modelExecutionConfigurationRef();
        return OntologyArtifactReader.forReviewedCompositions(boundStores.outputModules(), boundStores.evidenceSteps(), () -> {
          try {
            var prepared = prepareReviewedCompositions(configuration, boundStores, plan, object(execution, "compositionInput"));
            if (!sameCanonical(prepared.verified().binding(), object(execution, "compositionBinding"))) throw invalid();
            return prepared.verified();
          } catch (IOException failure) { throw new IllegalStateException("REVIEWED_COMPOSITION_SOURCE_READ_FAILED", failure); }
        }, inputReference);
      }
      if (boundFrozen.kind() == FrozenConfigurationKind.CURRENT_RECORD_CORRECTION) {
        ObjectNode execution = object(boundFrozen.document(), "refinementExecution");
        SeparatedBusinessPlan plan = SeparatedBusinessPlan.parse(null,
            CANONICAL.encodeCanonical(object(execution, "plan")).copyToByteArray());
        var source = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), plan.baseViewCheckpoint().address().runId());
        var sourceRef = source.analysisRun().analysisRunRequestReference();
        if (!referenceNode(new ArtifactReference(sourceRef.analysisRunRequestId(), sourceRef.sha256()))
                .equals(object(execution, "sourceRequestReference"))
            || !source.request().selectedSourceBasis().equals(bound.request().selectedSourceBasis())) throw invalid();
        var prepared = prepareCurrentRecordCorrection(configuration, stores, plan,
            bound.request().selectedSourceBasis(), source.analysisRun().runId());
        if (!sameCanonical(prepared.binding(), object(execution, "currentBinding"))) throw invalid();
        return new OntologyArtifactReader(prepared.sourceStore(), stores.evidenceSteps(), prepared.sourceStore(),
            refinementSourceReader(stores), null,
            currentCorrectionVerifier(configuration, plan, prepared, boundRunId, null));
      }
      if (boundFrozen.kind() == FrozenConfigurationKind.SEPARATED_HANDOFF_OR_VIEW || boundFrozen.kind() == FrozenConfigurationKind.LEGACY_REVIEWED_VIEW_ADOPTION || boundFrozen.kind() == FrozenConfigurationKind.SEMANTIC_CURRENT_BUSINESS_VIEW || boundFrozen.kind() == FrozenConfigurationKind.RESOLVED_SEMANTIC_BUSINESS_VIEW || (boundFrozen.kind() == FrozenConfigurationKind.PROTECTED_CORRESPONDENCE_BUSINESS_VIEW || boundFrozen.kind() == FrozenConfigurationKind.INDEPENDENT_SOURCE_BUSINESS_VIEW || boundFrozen.kind() == FrozenConfigurationKind.SCOPED_SOURCE_BUSINESS_VIEW || boundFrozen.kind() == FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW || boundFrozen.kind() == FrozenConfigurationKind.SCOPED_REFERENCE_BUSINESS_VIEW || boundFrozen.kind() == FrozenConfigurationKind.COMPACT_BUSINESS_READINESS || boundFrozen.kind() == FrozenConfigurationKind.CURRENT_RECORD_CORRECTION)) {
        ObjectNode planWire = object(object(boundFrozen.document(), "refinementExecution"), "plan");
        SeparatedBusinessPlan plan = SeparatedBusinessPlan.parse(
            null, CANONICAL.encodeCanonical(planWire).copyToByteArray());
        OntologyRunOutput boundOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), boundRunId)
            .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
        if (boundOutput == null) throw invalid();
        OntologyArtifactReader separatedReader = new OntologyArtifactReader(
            separatedCurrentViewStore(configuration, stores, plan, boundOutput.catalogCheckpoint()),
            stores.evidenceSteps());
        if (plan.profile() == SeparatedBusinessProfile.DERIVE_REVIEWED_BUSINESS_VIEW
            && plan.verifyFullArchive() && requestedKey == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML) {
          verifyBoundArchiveBeforeHtml(configuration, stores, bound, plan, separatedReader);
        }
        return separatedReader;
      }
      if (boundFrozen.kind() == FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION && boundFrozen.document().path("refinementExecution").isObject())
        return nativeAdoptionArtifactReader(configuration, stores, boundRunId);
      if (boundFrozen.kind() == FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION && boundFrozen.document().path("refinementExecution").isObject())
        return protectedByTargetArtifactReader(configuration, stores, boundRunId);
    }
    if (bound.request().requestKind() == AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        && bound.request().ontologyInputs().scopeSelection() != null
        && !bound.request().ontologyInputs().scopeSelection().prerequisiteRuns().isEmpty()) {
      FrozenConfiguration boundFrozen = reopenFrozen(configuration,
          bound.request().ontologyInputs().modelExecutionConfigurationRef());
      if (boundFrozen.document().path("refinementExecution").isNull()) {
        artifactModules = scopedPrerequisiteStore(configuration, stores, List.of(boundRunId),
            bound.request().selectedSourceBasis());
      }
    }
    OntologyArtifactReader existing =
        requestedKey == BusinessOutputArtifactKey.ONTOLOGY_TASK_RESULT
            ? new OntologyArtifactReader(artifactModules, stores.evidenceSteps(),
                artifactModules, artifactModules, refinementSourceReader(stores),
                scopedProjectionVerifier(stores.store(), configuration.journalDirectory()))
            : new OntologyArtifactReader(
                artifactModules,
                stores.evidenceSteps(),
                refinementBaseModulesForArtifact(configuration, stores, boundRunId),
                protectedPriorModulesForArtifact(configuration, stores, boundRunId),
                refinementSourceReader(stores),
                scopedProjectionVerifier(stores.store(), configuration.journalDirectory()));
    return new org.sourceanalysis.app.runtime.CompletedBusinessArtifactReader() {
      @Override
      public ArtifactView read(
          AnalysisRunId runId,
          AnalysisRunOutput output,
          BusinessOutputArtifactKey key,
          int maxBytes) {
        return existing.read(runId, output, key, maxBytes);
      }

      @Override
      public ArtifactView read(AnalysisRunId runId, AnalysisRunOutput output, ArtifactQuery query) {
        if (query.businessOutputArtifactKey()
            != BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU) {
          return existing.read(runId, output, query);
        }
        if (!boundRunId.equals(runId) || !boundRunId.value().equals(query.runId())) throw invalid();
        byte[] menu;
        try {
          menu = sourceMenu(configuration, stores, runId, query.taskRef());
        } catch (IOException failure) {
          throw invalid();
        }
        if (menu.length > query.maxBytes()) throw invalid();
        String digest = sha256(menu);
        return new ArtifactView(
            runId,
            query.businessOutputArtifactKey(),
            new ArtifactReference(
                ArtifactId.parse("ontology-menu-content:" + digest), Sha256Digest.parse(digest)),
            "ontology-refinement-source-menu-v1",
            "application/json",
            new String(menu, StandardCharsets.UTF_8));
      }
    };
  }

  /** Reopens only the handoff owner's small v19 declaration when full archive checking is requested. */
  private static void verifyBoundArchiveBeforeHtml(
      Configuration configuration, OpenedStores stores, PersistedAnalysisRunRequest bound,
      SeparatedBusinessPlan derivePlan, OntologyArtifactReader reader) throws IOException {
    if (bound.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED)
      throw invalid();
    OntologyRunOutput derivedOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), bound.analysisRun().runId())
        .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
    if (derivedOutput == null || derivedOutput.catalogCheckpoint() == null) throw invalid();
    var derived = reader.reopenCurrentBusinessView(derivedOutput.catalogCheckpoint());
    ModulePublicationReference handoffCheckpoint = derivePlan.scopedReference()
        ? derived.handoffCheckpoint() : derivePlan.semanticHandoffCheckpoint();
    if (derivePlan.scopedReference()
        && !sameCanonical(OntologyPublicationSupport.metadataNode(derivePlan.baseViewCheckpoint()),
            object(derived.adoptionPlan(), "baseViewCheckpoint"))) throw invalid();
    if (!handoffCheckpoint.equals(derived.handoffCheckpoint())) throw invalid();
    var handoff = reader.reopenSemanticHandoff(handoffCheckpoint);
    var inherited = new Prepared(handoff.sourceInputs(), handoff.sourceBasis(), null, null,
        JsonNodeFactory.instance.objectNode(), null, null, null);
    OntologyRunInputs boundInputs = bound.request().ontologyInputs();
    if (!bound.request().selectedSourceBasis().equals(handoff.sourceBasis())
        || !boundInputs.equals(inherited.inputs(boundInputs.modelExecutionConfigurationRef()))) throw invalid();
    var ownerAddress = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) handoff.checkpoint().address();
    var owner = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), ownerAddress.runId());
    if (owner.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || owner.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !owner.request().selectedSourceBasis().equals(handoff.sourceBasis())
        || !owner.request().ontologyInputs().equals(inherited.inputs(
            owner.request().ontologyInputs().modelExecutionConfigurationRef()))) throw invalid();
    OntologyRunOutput ownerOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), ownerAddress.runId())
        .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
    if (ownerOutput == null || !handoff.checkpoint().equals(ownerOutput.catalogCheckpoint())
        || !owner.request().selectedSourceBasis().equals(ownerOutput.sourceBasis())
        || !owner.request().ontologyInputs().evidenceInput().step05Reference().equals(ownerOutput.evidencePublication())
        || !owner.request().ontologyInputs().manifestFingerprint().equals(ownerOutput.manifestFingerprint())
        || !ownerOutput.executionComplete()
        || ownerOutput.contractComplete() != handoff.originalOutput().contractComplete()
        || ownerOutput.requiredScopeComplete() != handoff.originalOutput().requiredScopeComplete()
        || !ownerOutput.semanticReviewState().equals(handoff.originalOutput().semanticReviewState())) throw invalid();
    FrozenConfiguration ownerFrozen = reopenFrozen(configuration, owner.request().ontologyInputs().modelExecutionConfigurationRef());
    if (ownerFrozen.kind() != FrozenConfigurationKind.SEPARATED_HANDOFF_OR_VIEW) throw invalid();
    ObjectNode execution = object(ownerFrozen.document(), "refinementExecution");
    ObjectNode savedPlan = object(execution, "plan");
    SeparatedBusinessPlan seal = SeparatedBusinessPlan.parse(null, CANONICAL.encodeCanonical(savedPlan).copyToByteArray());
    ObjectNode state = handoff.semanticState();
    if (seal.profile() != SeparatedBusinessProfile.SEAL_SEMANTIC_HANDOFF
        || !sameCanonical(object(execution, "sourceRequest"), object(state, "sourceRequest"))
        || !sameCanonical(OntologyPublicationSupport.metadataNode(seal.currentCheckpoint()),
            object(object(state, "currentOrigin"), "checkpoint"))) throw invalid();
    ObjectNode signedArchive = object(object(state, "sealingProvenance"), "archiveInventory");
    if (!seal.archiveInventory().sha256().equals(text(signedArchive, "inventorySha256"))) throw invalid();
    ObjectNode verifiedArchive = verifyArchiveConservation(seal.archiveInventory().file(),
        seal.archiveInventory().sha256(), OntologyPublicationSupport.metadataNode(handoff.sourceBasis()));
    if (!sameCanonical(signedArchive, verifiedArchive)) throw invalid();
  }

  /** Creates a Reader tied to a persisted refinement run, never to a package-supplied journal. */
  private static OntologyArtifactReader nativeAdoptionArtifactReader(
      Configuration configuration, OpenedStores stores, AnalysisRunId runId) throws IOException {
    PersistedAnalysisRunRequest saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId);
    if (saved.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) throw invalid();
    FrozenConfiguration frozen = reopenFrozen(configuration, saved.request().ontologyInputs().modelExecutionConfigurationRef());
    if (frozen.kind() != FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION || !frozen.document().path("refinementExecution").isObject()) throw invalid();
    ObjectNode plan = object(object(frozen.document(), "refinementExecution"), "plan").deepCopy();
    if (!isCanonicalRelationAdoptionPlan(plan)) throw invalid();
    String expectedDigest = text(object(plan, "nativeRelationAdoption"), "sha256");
    return new OntologyArtifactReader(stores.outputModules(), stores.evidenceSteps(), stores.outputModules(),
        refinementSourceReader(stores), new ConfiguredNativeAdoptionVerifier(adoption -> {
          if (!expectedDigest.equals(sha256(CANONICAL.encodeCanonical(adoption).copyToByteArray()))) throw invalid();
          try {
            return verifyNativeAdoption(configuration, stores, plan, adoption);
          } catch (IOException failure) {
            throw invalid();
          }
        }));
  }

  private static OntologyArtifactReader protectedByTargetArtifactReader(
      Configuration configuration, OpenedStores stores, AnalysisRunId runId) throws IOException {
    var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId);
    if (saved.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) throw invalid();
    FrozenConfiguration frozen = reopenFrozen(configuration, saved.request().ontologyInputs().modelExecutionConfigurationRef());
    if (frozen.kind() != FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION) throw invalid();
    ObjectNode plan = object(object(frozen.document(), "refinementExecution"), "plan").deepCopy();
    ConfiguredByTargetCorrectionVerifier verifier = new ConfiguredByTargetCorrectionVerifier(receipt -> {
      if (!runId.value().equals(receipt.path("patchRunId").asText())) throw invalid();
      try { return verifyProtectedByTarget(configuration, stores, plan, receipt); }
      catch (IOException failure) { throw invalid(); }
    });
    return new OntologyArtifactReader(stores.outputModules(), stores.evidenceSteps(), stores.outputModules(),
        refinementSourceReader(stores), null, verifier);
  }

  /** Issues a task-local projection from a verified C publication and its exact prepared R0. */
  private record RefinementScopedBase(
      ModulePublicationReference checkpoint,
      SelectedSourceBasis sourceBasis,
      org.sourceanalysis.app.artifact.AnalysisStepPublicationReference evidencePublication,
      ArtifactControls controls,
      UseTaskManifest manifest,
      org.sourceanalysis.app.analysis.knowledge.OntologyVerifiedScopedSelection
          verifiedScopedSelection,
      List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome>
          publishedOutcomes,
      String moduleVersion,
      OntologyRefinementInput input) {}

  private static JsonNode scopedKindNode(OntologyUseKind kind) {
    return kind == null
        ? JsonNodeFactory.instance.nullNode()
        : JsonNodeFactory.instance.textNode(kind.name());
  }

  private static RefinementScopedBase reopenRefinementScopedBase(
      CanonicalModuleArtifactStore modules, OpenedStores stores,
      ModulePublicationReference reference, SelectedSourceBasis basis,
      OntologyRunInputs.ScopedSelection saved) throws IOException {
    return reopenRefinementScopedBase(null, modules, stores, reference, basis, saved, null, null);
  }

  private static RefinementScopedBase reopenRefinementScopedBase(
      CanonicalModuleArtifactStore modules, OpenedStores stores,
      ModulePublicationReference reference, SelectedSourceBasis basis,
      OntologyRunInputs.ScopedSelection saved, OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget) throws IOException {
    return reopenRefinementScopedBase(null, modules, stores, reference, basis, saved, scope, budget);
  }

  private static RefinementScopedBase reopenRefinementScopedBase(
      Configuration configuration,
      CanonicalModuleArtifactStore modules,
      OpenedStores stores,
      ModulePublicationReference reference,
      SelectedSourceBasis basis,
      OntologyRunInputs.ScopedSelection saved)
      throws IOException {
    return reopenRefinementScopedBase(configuration, modules, stores, reference, basis, saved, null, null);
  }

  private static RefinementScopedBase reopenRefinementScopedBase(
      Configuration configuration,
      CanonicalModuleArtifactStore modules,
      OpenedStores stores,
      ModulePublicationReference reference,
      SelectedSourceBasis basis,
      OntologyRunInputs.ScopedSelection saved,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget)
      throws IOException {
    if ((scope == null) != (budget == null)) throw invalid();
    var reader = new OntologyCheckpointReader(modules, stores.evidenceSteps(), null,
        configuration == null ? null : scopedProjectionVerifier(stores.store(), configuration.journalDirectory()));
    var kind = saved.readingKind();
    RefinementScopedBase result;
    if (kind == OntologyUseKind.COMPUTATION) {
      if (!saved.prerequisiteRuns().isEmpty()) throw invalid();
      var v = reader.reopenScopedComputation(reference, basis);
      OntologyRefinementInput input =
          scope == null
              ? null
              : OntologyRefinementInput.readScopedCanonical(
                  v.sourceBasis(),
                  v.checkpoint(),
                  v.evidencePublication(),
                  v.controls(),
                  v.verifiedScopedSelection(),
                  v.publishedOutcomes(),
                  scope,
                  budget);
      result =
          new RefinementScopedBase(
              v.checkpoint(),
              v.sourceBasis(),
              v.evidencePublication(),
              v.controls(),
              v.manifest(),
              v.verifiedScopedSelection(),
              v.publishedOutcomes(),
              v.verifiedCheckpointReceipt().moduleVersion(),
              input);
    } else {
      if (kind != null
          && kind != OntologyUseKind.REFERENCE
          && kind != OntologyUseKind.BUSINESS_BINDING) throw invalid();
      var v = reader.reopenScopedCatalog(reference, basis);
      if (!v.prerequisiteRuns().equals(saved.prerequisiteRuns())) throw invalid();
      OntologyRefinementInput input =
          scope == null ? null : OntologyRefinementInput.readScopedCatalog(v, scope, budget);
      result =
          new RefinementScopedBase(
              v.checkpoint(),
              v.sourceBasis(),
              v.evidencePublication(),
              v.controls(),
              v.manifest(),
              v.verifiedScopedSelection(),
              v.publishedOutcomes(),
              v.verifiedCheckpointReceipt().moduleVersion(),
              input);
    }
    var selection = result.verifiedScopedSelection();
    if (selection == null
        || !java.util.Objects.equals(kind, selection.readingKind())
        || !result.publishedOutcomes().stream()
            .map(x -> x.taskRef())
            .sorted()
            .toList()
            .equals(selection.stageTaskRefs())
        || result.publishedOutcomes().stream()
            .anyMatch(
                x ->
                    x.kind() == OntologyUseKind.LOCAL
                        || x.kind() != result.manifest().task(x.taskRef()).kind())) throw invalid();
    return result;
  }

  private static Prepared attachNativeGoal(
      Configuration configuration, OpenedStores stores, Prepared prepared,
      org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal goal) throws IOException {
    ObjectNode frozen = prepared.frozen();
    ObjectNode orchestration = object(frozen, "orchestration");
    if (!AFFECTED_SCOPED_TASK_READING_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"REFERENCE".equals(text(orchestration, "readingKind"))
        || !strictSortedStrings(array(object(orchestration, "scope"), "affectedTaskRefs"))
            .equals(List.of(goal.originalRecord().taskRef()))) throw invalid();
    VerifiedNativeOriginal original = verifyNativeOriginal(configuration, stores, goal, frozen, prepared.sourceBasis());
    var history = verifyNativeHistory(configuration, stores, original, frozen, prepared.sourceBasis());
    ObjectNode feedback = verifyNativeCorrectionFeedback(configuration, stores, original, frozen, prepared.sourceBasis());
    var target = feedback == null ? VerifiedNativeRecordCorrectionTarget.authenticated(goal.sourceBasisSha256(),
        goal.originalRecord().taskRef(), goal.originalRecord().category(), goal.originalRecord().path(),
        original.originalReceiptSha256(), original.stableIdentity(), history)
        : VerifiedNativeRecordCorrectionTarget.authenticated(goal.sourceBasisSha256(),
        goal.originalRecord().taskRef(), goal.originalRecord().category(), goal.originalRecord().path(),
        original.originalReceiptSha256(), original.stableIdentity(), history, feedback);
    frozen.put("schemaVersion", NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA);
    orchestration.set("nativeReferenceRecordCorrectionGoal", goal.toJson());
    orchestration.put("nativeReferenceRecordCorrectionGoalSha256", goal.canonicalSha256());
    ArtifactControls controls = prepared.outputControls();
    if (feedback != null) {
      String feedbackResource = "/prompts/evidence-ontology/use-first-v3/reference-corroboration-v2-feedback.zh.txt";
      byte[] extra = resourceBytes(feedbackResource);
      orchestration.put("feedbackPromptSha256", sha256(extra));
      controls = new ArtifactControls(controls.toolchainSha256(), controls.profileSha256(),
          controls.schemaBundleSha256(), Sha256Digest.parse(nativeFeedbackPromptBundle()), controls.artifactPolicyRegistryRef());
      frozen.set("outputControls", controlsNode(controls));
    }
    validateFrozenNativeReferenceRecord(frozen);
    return new Prepared(prepared.provisionalInputs(), prepared.sourceBasis(), prepared.corpus(),
        controls, frozen, prepared.useExecutionContext().withNativeCorrectionTarget(target),
        prepared.firstUseCheckpoint(), prepared.refinementExecutionContext());
  }

  private static String nativeFeedbackPromptBundle() {
    List<byte[]> promptBytes = new ArrayList<>();
    for (String key : scopedResourceKeys(List.of(OntologyUseKind.REFERENCE),
        ReferenceReadingCapability.GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION))
      promptBytes.add(resourceBytes("/prompts/evidence-ontology/" + key));
    promptBytes.add(resourceBytes("/prompts/evidence-ontology/use-first-v3/reference-corroboration-v2-feedback.zh.txt"));
    return framedSha256(promptBytes);
  }

  /** Reopens the exact prior native attempt and binds feedback to its saved fixed scene. */
  private static ObjectNode verifyNativeCorrectionFeedback(Configuration configuration, OpenedStores stores,
      VerifiedNativeOriginal original, ObjectNode currentFrozen, SelectedSourceBasis basis) throws IOException {
    return verifyNativeCorrectionFeedback(configuration, stores, original, currentFrozen, basis, 0);
  }

  private static ObjectNode verifyNativeCorrectionFeedback(Configuration configuration, OpenedStores stores,
      VerifiedNativeOriginal original, ObjectNode currentFrozen, SelectedSourceBasis basis, int depth) throws IOException {
    var goal = original.goal();
    var prior = goal.priorNativeRAttempt();
    if (prior == null) return null;
    if (depth >= 3) throw invalid();
    ObjectNode currentOrchestration = object(currentFrozen, "orchestration");
    if (!"ontology-use-reference-v3-corroboration-v2".equals(text(currentOrchestration, "modelProtocol"))) throw invalid();
    PersistedAnalysisRunRequest saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), prior.priorRunId());
    AnalysisRunRequest request = saved.request();
    if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !basis.equals(request.selectedSourceBasis()) || request.ontologyInputs().scopeSelection() == null
        || !goal.scopeReceiptSha256().equals(request.ontologyInputs().scopeSelection().receiptSha256())
        || !prior.frozenConfigSha256().equals(request.ontologyInputs().modelExecutionConfigurationRef().sha256().value())) throw invalid();
    ObjectNode frozen = reopenHistoricalConfiguration(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
    if (!NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion")) || !frozen.path("refinementExecution").isNull()) throw invalid();
    validateFrozenNativeReferenceRecord(frozen);
    ObjectNode previousOrchestration = object(frozen, "orchestration");
    if (!Set.of("ontology-use-reference-v3-corroboration-v1", "ontology-use-reference-v3-corroboration-v2")
        .contains(text(previousOrchestration, "modelProtocol"))) throw invalid();
    var priorGoal = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.parse(
        object(previousOrchestration, "nativeReferenceRecordCorrectionGoal"));
    if (!goal.originalCheckpoint().equals(priorGoal.originalCheckpoint())
        || !goal.originalRecord().equals(priorGoal.originalRecord())
        || !sameNativeCanonical(goal.toJson().path("originalRecord"), priorGoal.toJson().path("originalRecord"))
        || !goal.sourceBasisSha256().equals(priorGoal.sourceBasisSha256())
        || !goal.scopeReceiptSha256().equals(priorGoal.scopeReceiptSha256())
        || !goal.useManifestSha256().equals(priorGoal.useManifestSha256())
        || !goal.derivedStableIdentity(policySourceKey(basis)).equals(priorGoal.derivedStableIdentity(policySourceKey(basis)))
        || !goal.historicalAttempts().equals(priorGoal.historicalAttempts())
        || !sameNativeCanonical(array(previousOrchestration, "prerequisiteRuns"), array(currentOrchestration, "prerequisiteRuns"))
        || !sameNativeCanonical(array(object(frozen, "selectedScope"), "taskRefs"), array(object(currentFrozen, "selectedScope"), "taskRefs"))) throw invalid();
    ObjectNode previousBudget = object(previousOrchestration, "budget"), currentBudget = object(currentOrchestration, "budget");
    for (String field : List.of("cohortId", "sourceBasisSha256", "completeGeneratedEntryIds", "maxStarts", "cohortMaxConcurrency"))
      if (!sameNativeCanonical(previousBudget.get(field), currentBudget.get(field))) throw invalid();
    String jobKey = sha256(prior.taskRef().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), prior.priorRunId(), "ontology-entry-pair");
    ObjectNode attempts = journal.ontologyRefinementRecordAttemptSnapshot(original.stableIdentity(), 3);
    int found = 0;
    for (JsonNode round : array(attempts, "occupiedRounds")) {
      if (!round.isIntegralNumber() || !round.canConvertToInt()) throw invalid();
      ObjectNode origin = journal.ontologyRefinementRecordAttemptOrigin(original.stableIdentity(), round.intValue(), 3).orElseThrow(OntologyConfiguredRuntime::invalid);
      if (prior.priorRunId().value().equals(origin.path("runId").asText())
          && jobKey.equals(origin.path("taskKey").asText()) && prior.inputFingerprint().equals(origin.path("inputFingerprint").asText())) found++;
    }
    if (found != 1) throw invalid();
    var readingBinding = journal.bindOntologyReadingBudget(text(previousBudget, "sourceBasisSha256"),
        strictSortedStrings(array(previousBudget, "completeGeneratedEntryIds")), positiveInt(previousBudget, "maxStarts"),
        positiveInt(previousBudget, "cohortMaxConcurrency"));
    if (!readingBinding.cohortId().equals(text(previousBudget, "cohortId"))) throw invalid();
    ObjectNode physical = JsonNodeFactory.instance.objectNode();
    physical.put("runId", prior.priorRunId().value());
    physical.put("phase", "ontologyEntryPair");
    physical.put("taskRef", prior.taskRef());
    physical.put("fingerprint", prior.inputFingerprint());
    journal.verifyCompletedOntologyReadingRecordStart(readingBinding, original.stableIdentity(),
        sha256(CANONICAL.encodeCanonical(physical).copyToByteArray()));
    ObjectNode started = journal.readOntologyStarted(jobKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    ObjectNode savedOutcome = journal.readOntologyOutcome(jobKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    var raw = journal.readOntologyRaw(jobKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    var outcome = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(savedOutcome);
    requireFields(started, Set.of("schemaVersion", "taskRef", "fingerprint", "providerBindingKey", "quotaScope", "maxAttempts"));
    if (!prior.startedSha256().equals(sha256(CANONICAL.encodeCanonical(started).copyToByteArray()))
        || !prior.outcomeSha256().equals(sha256(CANONICAL.encodeCanonical(savedOutcome).copyToByteArray()))
        || !"ontology-started-v1".equals(started.path("schemaVersion").asText())
        || positiveInt(started, "maxAttempts") != 1 || !prior.taskRef().equals(started.path("taskRef").asText())
        || !prior.inputFingerprint().equals(started.path("fingerprint").asText())
        || !prior.inputFingerprint().equals(outcome.inputFingerprint())
        || raw.status() != StructuredModelRawCapture.Status.COMPLETE || raw.capturedUtf8() == null
        || !prior.rawSha256().equals(sha256(raw.capturedUtf8().copyToByteArray()))
        || !sameNativeCanonical(CANONICAL.parseStrictJson(raw.capturedUtf8()), savedOutcome.path("response"))) throw invalid();
    ObjectNode metadata = outcome.completeMetadata();
    if (!metadata.path("requestStarted").asBoolean(false) || !metadata.path("requestEnded").asBoolean(false)
        || metadata.path("reused").asBoolean(true)
        || !started.path("providerBindingKey").equals(metadata.path("providerBindingKey"))
        || !started.path("quotaScope").equals(metadata.path("quotaScope"))) throw invalid();
    OntologyRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), prior.priorRunId())
        .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
    if (output == null || output.catalogCheckpoint() == null || !basis.equals(output.sourceBasis())
        || !(output.catalogCheckpoint().address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || !prior.priorRunId().equals(address.runId())) throw invalid();
    var modules = scopedPrerequisiteStore(configuration, stores, List.of(prior.priorRunId()), basis);
    var checkpoint = new OntologyCheckpointReader(modules, stores.evidenceSteps(), refinementSourceReader(stores))
        .reopenScopedCatalog(output.catalogCheckpoint(), basis);
    new OntologyArtifactReader(modules, stores.evidenceSteps(), modules, refinementSourceReader(stores))
        .verifyScopedCatalogOutputClaims(output, checkpoint);
    var published = checkpoint.publishedOutcomes().stream().filter(v -> prior.taskRef().equals(v.taskRef())).toList();
    if (published.size() != 1 || !sameNativeCanonical(published.get(0).toJson(),
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome.from(outcome).toJson())) throw invalid();
    ObjectNode priorPrepared = outcome.preparedSnapshot();
    ObjectNode priorMap = object(priorPrepared, "sourceMap");
    var prepared = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory
        .reopenCapturedReferenceRequest(checkpoint.manifest(), priorPrepared);
    ObjectNode nestedFeedback = verifyNativeCorrectionFeedback(configuration, stores,
        new VerifiedNativeOriginal(priorGoal, original.stableIdentity(), original.originalReceiptSha256(), original.originalRunId()),
        frozen, basis, depth + 1);
    JsonNode priorCapturedFeedback = prepared.packet().input().get("correctionFeedback");
    if (nestedFeedback == null ? priorCapturedFeedback != null : !sameNativeCanonical(nestedFeedback, priorCapturedFeedback)) throw invalid();
    org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceProtocol(
        prepared.packet().input(), priorMap, text(previousOrchestration, "modelProtocol"));
    org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceEvidenceMenu(prepared.packet().input(), priorMap);
    JsonNode response = savedOutcome.path("response"), binding = response.at(prior.bindingPath());
    if (!binding.isObject() || !prior.canonicalPreimageSha256().equals(sha256(CANONICAL.encodeCanonical(binding).copyToByteArray()))) throw invalid();
    String variant = prepared.packet().task().recipe().path("kindVariant").asText();
    String root, firstField, secondField, firstDefinitions, secondDefinitions;
    if ("SOURCE_SELECTION".equals(variant)) {
      root = "comparisons"; firstField = "sourceEntityKey"; secondField = "currentEntityKey";
      firstDefinitions = "candidateDefinitions"; secondDefinitions = "currentDefinitions";
    } else if ("GENERAL_LINK".equals(variant)) {
      root = "linkResults"; firstField = "leftEntityKey"; secondField = "rightEntityKey";
      firstDefinitions = "leftDefinitions"; secondDefinitions = "rightDefinitions";
    } else throw invalid();
    String oldPath = goal.originalRecord().path();
    if (!oldPath.startsWith("/" + root + "/") || !prior.bindingPath().startsWith("/" + root + "/")
        || !oldPath.endsWith("/relation") || oldPath.indexOf("/bindings/") < 0
        || !oldPath.substring(0, oldPath.indexOf("/bindings/")).equals(prior.bindingPath().substring(0, prior.bindingPath().indexOf("/bindings/")))) throw invalid();
    String scenePointer = oldPath.substring(0, oldPath.indexOf("/bindings/"));
    if (response.at(scenePointer + "/bindings").size() != 1) throw invalid();
    String sceneKey = scenePointer.substring(root.length() + 2).replace("~1", "/").replace("~0", "~");
    JsonNode scene = priorMap.path("useFirstEndpointCatalog").path(sceneKey);
    String first = binding.path(firstField).asText(), second = binding.path(secondField).asText();
    var originalJournal = new PrivateModelJobResultStore(configuration.journalDirectory(), original.originalRunId(), "ontology-entry-pair");
    ObjectNode originalOutcome = originalJournal.readOntologyOutcome(jobKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    JsonNode oldBinding = originalOutcome.path("response").at(oldPath.substring(0, oldPath.length() - "/relation".length()));
    JsonNode oldScene = originalOutcome.path("preparedSnapshot").path("sourceMap").path("useFirstEndpointCatalog").path(sceneKey);
    String oldFirst = oldBinding.path(firstField).asText(), oldSecond = oldBinding.path(secondField).asText();
    if (!scene.isObject() || scene.isEmpty() || !sameNativeCanonical(oldScene, scene)
        || first.isBlank() || second.isBlank() || oldFirst.isBlank() || oldSecond.isBlank()
        || !scene.path(firstDefinitions).has(first) || !scene.path(secondDefinitions).has(second)
        || !oldScene.path(firstDefinitions).has(oldFirst) || !oldScene.path(secondDefinitions).has(oldSecond)) throw invalid();
    for (var error : goal.namedErrors()) {
      JsonNode value = response.at(error.fieldPath());
      if (value.isMissingNode() || !error.beforeSha256().equals(sha256(CANONICAL.encodeCanonical(value).copyToByteArray()))) throw invalid();
    }
    ObjectNode feedback = JsonNodeFactory.instance.objectNode();
    feedback.put("schemaVersion", "ontology-reference-correction-feedback-v1");
    feedback.set("priorNativeRAttempt", goal.toJson().get("priorNativeRAttempt").deepCopy());
    feedback.set("priorResponse", response.deepCopy());
    if (!savedOutcome.path("validation").path("diagnostics").isArray()) throw invalid();
    feedback.set("priorDiagnostics", savedOutcome.path("validation").path("diagnostics").deepCopy());
    feedback.set("namedErrors", goal.toJson().get("namedErrors").deepCopy());
    return feedback;
  }

  private static String policySourceKey(SelectedSourceBasis basis) {
    return OntologyPublicationSupport.sourceKeyFor(basis);
  }

  private static void validateFrozenNativeReferenceRecord(ObjectNode frozen) {
    if (!NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    if (frozen.path("refinementExecution").isObject()) {
      requireFields(frozen, SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
      validateFrozenScopedRefinement(frozen, false);
      return;
    }
    ObjectNode orchestration = object(frozen, "orchestration");
    var goal = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.parse(
        object(orchestration, "nativeReferenceRecordCorrectionGoal"));
    if (goal.priorNativeRAttempt() == null ? orchestration.has("feedbackPromptSha256")
        : !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.feedbackPromptSha256()
            .equals(orchestration.path("feedbackPromptSha256").asText())) throw invalid();
    if (goal.priorNativeRAttempt() != null
        && !nativeFeedbackPromptBundle().equals(text(object(frozen, "outputControls"), "promptBundleSha256"))) throw invalid();
    if (!goal.canonicalSha256().equals(text(orchestration, "nativeReferenceRecordCorrectionGoalSha256"))
        || !"REFERENCE".equals(text(orchestration, "readingKind"))
        || !strictSortedStrings(array(object(orchestration, "scope"), "affectedTaskRefs"))
            .equals(List.of(goal.originalRecord().taskRef()))) throw invalid();
    ObjectNode v16 = frozen.deepCopy();
    v16.put("schemaVersion", AFFECTED_SCOPED_TASK_READING_SCHEMA);
    object(v16, "orchestration").remove(List.of("nativeReferenceRecordCorrectionGoal", "nativeReferenceRecordCorrectionGoalSha256", "feedbackPromptSha256"));
    validateFrozenAffectedScopedTaskReading(v16);
  }

  private static void validateFrozenProtectedTargetCorrection(ObjectNode frozen) {
    if (!PROTECTED_TARGET_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    requireFields(frozen, SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    if (!frozen.path("refinementExecution").isObject()) throw invalid();
    validateFrozenScopedRefinement(frozen, false);
  }

  /** An original native record verified from the actual saved run, never from goal claims alone. */
  private record VerifiedNativeOriginal(
      org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal goal,
      String stableIdentity, String originalReceiptSha256, AnalysisRunId originalRunId) {}

  private static VerifiedNativeOriginal verifyNativeOriginal(
      Configuration configuration, OpenedStores stores,
      org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal goal,
      ObjectNode currentFrozen, SelectedSourceBasis currentBasis) throws IOException {
    ModulePublicationReference reference = goal.originalCheckpoint();
    if (!(reference.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address))
      throw invalid();
    AnalysisRunId originalRun = address.runId();
    PersistedAnalysisRunRequest saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), originalRun);
    AnalysisRunRequest request = saved.request();
    if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !request.selectedSourceBasis().equals(currentBasis)) throw invalid();
    OntologyRunInputs inputs = request.ontologyInputs();
    if (inputs.operation() != OntologyRunInputs.Operation.CATALOG || inputs.firstRoundCheckpoint() != null
        || inputs.scopeSelection() == null) throw invalid();
    AnalysisRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), originalRun)
        .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (output.ontologyOutput() == null
        || output.ontologyOutput().kind() != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !reference.equals(output.ontologyOutput().catalogCheckpoint())
        || !currentBasis.equals(output.ontologyOutput().sourceBasis())
        || !inputs.evidenceInput().step05Reference().equals(output.ontologyOutput().evidencePublication())
        || !inputs.manifestFingerprint().equals(output.ontologyOutput().manifestFingerprint())) throw invalid();
    ObjectNode historical = reopenHistoricalNativeFrozen(configuration, inputs.modelExecutionConfigurationRef());
    ObjectNode oldOrchestration = object(historical, "orchestration");
    ObjectNode currentOrchestration = object(currentFrozen, "orchestration");
    ObjectNode oldIdentity = object(oldOrchestration, "identity");
    ObjectNode currentIdentity = object(currentOrchestration, "identity");
    ObjectNode oldBudget = object(oldOrchestration, "budget");
    ObjectNode currentBudget = object(currentOrchestration, "budget");
    ArrayNode originalPriors = OntologyRuntimeCodec.prerequisiteRunsToJson(inputs.scopeSelection().prerequisiteRuns());
    if (!sameNativeCanonical(originalPriors, array(oldOrchestration, "prerequisiteRuns"))
        || !sameNativeCanonical(originalPriors, array(currentOrchestration, "prerequisiteRuns"))) throw invalid();
    if (!sameNativeCanonical(object(historical, "sourceBasis"), sourceBasisNode(currentBasis))
        || !sameNativeCanonical(array(object(historical, "selectedScope"), "taskRefs"),
            ONTOLOGY_CODEC.requestJson(request).path("ontologyInputs").path("selectedTaskRefs"))
        || !sameNativeCanonical(object(historical, "selectedScope"), object(currentFrozen, "selectedScope"))
        || !goal.scopeReceiptSha256().equals(inputs.scopeSelection().receiptSha256())
        || !goal.scopeReceiptSha256().equals(text(oldIdentity, "scopeReceiptSha256"))
        || !goal.scopeReceiptSha256().equals(sha256(CANONICAL.encodeCanonical(
            object(object(oldOrchestration, "scope"), "receipt")).copyToByteArray()))
        || !goal.scopeReceiptSha256().equals(text(currentIdentity, "scopeReceiptSha256"))
        || !goal.useManifestSha256().equals(text(oldIdentity, "useManifestSha256"))
        || !goal.useManifestSha256().equals(text(currentIdentity, "useManifestSha256"))
        || !goal.sourceBasisSha256().equals(text(oldBudget, "sourceBasisSha256"))
        || !goal.sourceBasisSha256().equals(text(currentBudget, "sourceBasisSha256"))) throw invalid();
    for (String field : List.of("cohortId", "sourceBasisSha256", "completeGeneratedEntryIds", "maxStarts", "cohortMaxConcurrency"))
      if (!sameNativeCanonical(oldBudget.get(field), currentBudget.get(field))) throw invalid();
    ObjectNode oldUse = object(historical, "useExecution");
    UseTaskManifest oldManifest = UseTaskManifest.reopen(object(oldUse, "useManifest"));
    if (!goal.useManifestSha256().equals(oldManifest.canonicalSha256())
        || !goal.useManifestSha256().equals(text(oldUse, "useManifestSha256"))
        || !oldManifest.sourceKey().equals(text(oldIdentity, "sourceKey"))
        || !oldManifest.sourceKey().equals(text(currentIdentity, "sourceKey"))) throw invalid();
    var checkpoint = new org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader(
        scopedPrerequisiteStore(configuration, stores, List.of(originalRun), currentBasis),
        stores.evidenceSteps(), refinementSourceReader(stores))
        .reopenScopedCatalog(reference, currentBasis);
    var selection = checkpoint.verifiedScopedSelection();
    if (!reference.equals(checkpoint.checkpoint())
        || !inputs.evidenceInput().step05Reference().equals(checkpoint.evidencePublication())
        || !checkpoint.prerequisiteRuns().equals(inputs.scopeSelection().prerequisiteRuns())
        || !goal.scopeReceiptSha256().equals(selection.scopeReceiptSha256())
        || !selection.finalTaskRefs().equals(inputs.selectedTaskRefs().stream().sorted().toList())
        || !selection.stageTaskRefs().contains(goal.originalRecord().taskRef())
        || !goal.useManifestSha256().equals(checkpoint.manifest().canonicalSha256())
        || !sameNativeCanonical(controlsNode(checkpoint.controls()), object(historical, "outputControls"))) throw invalid();
    var matches = checkpoint.publishedOutcomes().stream()
        .filter(outcome -> goal.originalRecord().taskRef().equals(outcome.taskRef())).toList();
    if (matches.size() != 1) throw invalid();
    var published = matches.get(0);
    if (published.kind() != OntologyUseKind.REFERENCE || !published.structureValid()
        || published.response().isEmpty()
        || !goal.originalRecordHash("inputFingerprint").equals(published.inputFingerprint())
        || !goal.originalRecordHash("responseFingerprint").equals(published.responseFingerprint())) throw invalid();
    JsonNode rawRecord = published.response().get().toJson().at(goal.originalRecord().path());
    if (!rawRecord.isObject()
        || !goal.originalRecordHash("canonicalPreimageSha256").equals(
            sha256(CANONICAL.encodeCanonical(rawRecord).copyToByteArray()))) throw invalid();
    var completeRecords = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites
        .completeRecordDirectory(published.taskRef(), published.kind(), published.response().get().toJson());
    if (!completeRecords.contains(goal.originalRecord())) throw invalid();
    String taskKey = sha256(goal.originalRecord().taskRef().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    PrivateModelJobResultStore privateStore = new PrivateModelJobResultStore(
        configuration.journalDirectory(), originalRun, "ontology-entry-pair");
    ObjectNode started = privateStore.readOntologyStarted(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    ObjectNode outcome = privateStore.readOntologyOutcome(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    var capture = privateStore.readOntologyRaw(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    requireFields(started, Set.of("schemaVersion", "taskRef", "fingerprint", "providerBindingKey", "quotaScope", "maxAttempts"));
    if (positiveInt(started, "maxAttempts") != 1) throw invalid();
    var actual = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(outcome);
    ObjectNode metadata = actual.completeMetadata();
    if (!"ontology-started-v1".equals(text(started, "schemaVersion"))
        || !goal.originalRecord().taskRef().equals(text(started, "taskRef"))
        || !published.inputFingerprint().equals(text(started, "fingerprint"))
        || !text(started, "providerBindingKey").equals(text(metadata, "providerBindingKey"))
        || !text(started, "quotaScope").equals(text(metadata, "quotaScope"))
        || !metadata.path("requestStarted").asBoolean(false) || !metadata.path("requestEnded").asBoolean(false)
        || metadata.path("reused").asBoolean(true)
        || capture.status() != StructuredModelRawCapture.Status.COMPLETE || capture.capturedUtf8() == null
        || !goal.originalRecordHash("rawSha256").equals(sha256(capture.capturedUtf8().copyToByteArray()))
        || !sameNativeCanonical(CANONICAL.parseStrictJson(capture.capturedUtf8()), actual.response().orElseThrow(OntologyConfiguredRuntime::invalid).toJson())
        || !sameNativeCanonical(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome.from(actual).toJson(), published.toJson())
        || !sameNativeCanonical(object(actual.preparedSnapshot(), "sourceMap"), published.sourceMap())) throw invalid();
    return new VerifiedNativeOriginal(goal, goal.derivedStableIdentity(oldManifest.sourceKey()),
        reference.moduleReceiptSha256().value(), originalRun);
  }

  /** Read the content-addressed old configuration without applying today's framework resources. */
  private static ObjectNode reopenHistoricalNativeFrozen(Configuration configuration, ArtifactReference reference)
      throws IOException {
    ObjectNode frozen = reopenHistoricalConfiguration(configuration, reference);
    if (!Set.of(SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA, AFFECTED_SCOPED_TASK_READING_SCHEMA).contains(text(frozen, "schemaVersion"))
        || !frozen.path("refinementExecution").isNull()) throw invalid();
    return frozen;
  }

  private static ObjectNode reopenHistoricalConfiguration(Configuration configuration, ArtifactReference reference)
      throws IOException {
    if (reference == null || !reference.artifactId().value().equals(FROZEN_PREFIX + reference.sha256().value())) throw invalid();
    Path file = configuration.journalDirectory().resolve("ontology-configurations").resolve(reference.sha256().value() + ".json");
    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(file)) throw invalid();
    byte[] bytes = Files.readAllBytes(file);
    if (!reference.sha256().value().equals(sha256(bytes))) throw invalid();
    JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
    JsonNode canonical = parseCanonicalFrozen(bytes, parsed);
    if (!(canonical instanceof ObjectNode frozen)) throw invalid();
    return frozen;
  }

  private static boolean sameNativeCanonical(JsonNode first, JsonNode second) {
    return first != null && second != null && CANONICAL.encodeCanonical(first).equals(CANONICAL.encodeCanonical(second));
  }

  /** Discovers complete already-started history under the controlled serial legacy boundary. */
  private static void requireCompleteNativeHistory(
      Configuration configuration, OpenedStores stores, VerifiedNativeOriginal original,
      ObjectNode currentFrozen, SelectedSourceBasis basis) throws IOException {
    var goal = original.goal();
    ObjectNode budget = object(object(currentFrozen, "orchestration"), "budget");
    var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), original.originalRunId(), "ontology-refinement");
    var binding = journal.bindOntologyReadingBudget(text(budget, "sourceBasisSha256"),
        strictSortedStrings(array(budget, "completeGeneratedEntryIds")), positiveInt(budget, "maxStarts"),
        positiveInt(budget, "cohortMaxConcurrency"));
    if (!text(budget, "cohortId").equals(binding.cohortId())
        || journal.ontologyReadingBudget(binding).path("inFlight").asInt(-1) != 0) throw invalid();
    Set<String> found = new java.util.TreeSet<>();
    Map<AnalysisRunId, NativeHistoryRun> runCache = new LinkedHashMap<>();
    for (var identity : journal.listOntologyRefinementJobIdentities()) {
      NativeHistoryRun prior = runCache.get(identity.runId());
      if (prior == null) {
        PersistedAnalysisRunRequest saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), identity.runId());
        AnalysisRunRequest request = saved.request();
        if (request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) throw invalid();
        if (!basis.equals(request.selectedSourceBasis())) {
          prior = new NativeHistoryRun(request, null, null);
        } else {
          ObjectNode historical = reopenHistoricalConfiguration(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
          ObjectNode execution = object(historical, "refinementExecution");
          ObjectNode plan = object(execution, "plan");
          if (!goal.originalCheckpoint().equals(OntologyPublicationSupport.metadataModuleReference(object(plan, "baseCatalogCheckpoint")))) {
            if (!sameNativeCanonical(object(historical, "sourceBasis"), sourceBasisNode(basis))
                || !text(execution, "planSha256").equals(sha256(CANONICAL.encodeCanonical(plan).copyToByteArray()))) throw invalid();
            prior = new NativeHistoryRun(request, historical, plan);
          } else {
            if (request.ontologyInputs().scopeSelection() == null
                || !goal.scopeReceiptSha256().equals(request.ontologyInputs().scopeSelection().receiptSha256())
                || !sameNativeCanonical(object(historical, "sourceBasis"), sourceBasisNode(basis))
                || !request.ontologyInputs().manifestFingerprint().equals(text(object(historical, "manifest"), "fingerprint"))
                || !request.ontologyInputs().manifestFingerprint().equals(text(object(currentFrozen, "manifest"), "fingerprint"))
                || !sameNativeCanonical(ONTOLOGY_CODEC.requestJson(request).path("ontologyInputs").path("evidenceInput"),
                    object(currentFrozen, "upstreamRefs").get("evidenceInput"))
                || !sameNativeCanonical(array(object(historical, "selectedScope"), "taskRefs"),
                    array(object(currentFrozen, "selectedScope"), "taskRefs"))
                || !text(execution, "planSha256").equals(sha256(CANONICAL.encodeCanonical(plan).copyToByteArray()))) throw invalid();
            prior = new NativeHistoryRun(request, historical, plan);
          }
        }
        runCache.put(identity.runId(), prior);
      }
      if (prior.plan() == null) continue;
      ObjectNode historical = prior.frozen();
      ObjectNode plan = prior.plan();
      if (!goal.originalCheckpoint().equals(OntologyPublicationSupport.metadataModuleReference(object(plan, "baseCatalogCheckpoint")))) {
        boolean activity = journal.readOntologyStarted(identity.runId(), identity.jobKey()).isPresent()
            || journal.readOntologyOutcome(identity.runId(), identity.jobKey()).isPresent()
            || journal.readOntologyRaw(identity.runId(), identity.jobKey()).isPresent();
        rejectAlternateNativeHistoryTarget(goal, plan, identity.jobKey(), activity);
        continue;
      }
      List<ObjectNode> tasks = new ArrayList<>();
      for (JsonNode row : array(plan, "tasks")) {
        if (!(row instanceof ObjectNode entry)) throw invalid();
        JsonNode taskNode = entry.has("task") ? entry.get("task") : entry;
        if (!(taskNode instanceof ObjectNode task)) throw invalid();
        if (identity.jobKey().equals(task.path("taskKey").asText())) tasks.add(entry);
      }
      if (tasks.size() != 1) throw invalid();
      ObjectNode entry = tasks.get(0);
      ObjectNode task = entry.has("task") ? object(entry, "task") : entry;
      if (!"BUILD".equals(text(task, "kind"))) continue;
      if (isNativeRelationReplacementPlan(plan) || isProtectedScopedCorrectionPlan(plan)) RefinementTaskPlan.fromScopedRelationTask(entry);
      JsonNode slotsNode = entry.get("targetSlots");
      List<String> matchingSlots = new ArrayList<>();
      if (slotsNode instanceof ObjectNode slots) {
        var iterator = slots.fields();
        while (iterator.hasNext()) {
          var slotEntry = iterator.next();
          if (slotEntry.getKey().isBlank() || !(slotEntry.getValue() instanceof ObjectNode slot)) throw invalid();
          requireFields(slot, Set.of("targetRef", "facet", "requestedKinds", "sourceRoles"));
          ObjectNode target = object(slot, "targetRef");
          ObjectNode facet = object(slot, "facet");
          if (!slot.path("requestedKinds").isArray() || !slot.path("sourceRoles").isObject()) throw invalid();
          if (nativeHistoryTargetMatches(goal, target, facet)) matchingSlots.add(slotEntry.getKey());
        }
      } else {
        // Old unslotted plans cannot prove that a matching candidate was not a correction.
        for (JsonNode candidate : array(task, "candidateMenu")) {
          JsonNode facets = candidate.path("sourceFacets");
          if (!facets.isArray()) throw invalid();
          for (JsonNode facet : facets)
            if (nativeHistoryTargetMatches(goal, facet, candidate.path("record"))) throw invalid();
        }
        continue;
      }
      if (matchingSlots.isEmpty()) continue;
      if (matchingSlots.size() != 1) throw invalid();
      if (NATIVE_RELATION_REPLACEMENT_SCHEMA.equals(text(historical, "schemaVersion")) || isNativeRelationReplacementPlan(plan)) throw invalid();
      var started = journal.readOntologyStarted(identity.runId(), identity.jobKey());
      var outcome = journal.readOntologyOutcome(identity.runId(), identity.jobKey());
      var raw = journal.readOntologyRaw(identity.runId(), identity.jobKey());
      if (started.isEmpty()) {
        if (raw.isPresent() || outcome.isPresent()) throw invalid();
        continue;
      }
      if (outcome.isEmpty() || raw.isEmpty() || raw.get().capturedUtf8() == null) throw invalid();
      if (!PROTECTED_SCOPED_CORRECTION_SCHEMA.equals(text(historical, "schemaVersion")) || !isProtectedScopedCorrectionPlan(plan)) throw invalid();
      if (!found.add(nativeHistoryIdentity(identity.runId(), identity.jobKey(), matchingSlots.get(0)))) throw invalid();
    }
    Set<String> supplied = new java.util.TreeSet<>();
    for (var attempt : goal.historicalAttempts())
      if (!supplied.add(nativeHistoryIdentity(attempt.priorRunId(), attempt.taskKey(), attempt.targetSlot()))) throw invalid();
    if (!found.equals(supplied) || journal.ontologyReadingBudget(binding).path("inFlight").asInt(-1) != 0) throw invalid();
  }

  /** Per-discovery cache entry; the frozen tree is reopened once per actual run. */
  private record NativeHistoryRun(AnalysisRunRequest request, ObjectNode frozen, ObjectNode plan) {}

  private static void rejectAlternateNativeHistoryTarget(
      org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal goal,
      ObjectNode historicalPlan, String jobKey, boolean hasRecordedActivity) {
    if (goal.originalCheckpoint().equals(OntologyPublicationSupport.metadataModuleReference(
        object(historicalPlan, "baseCatalogCheckpoint"))) || !hasRecordedActivity) return;
    List<ObjectNode> matches = new ArrayList<>();
    for (JsonNode node : array(historicalPlan, "tasks")) {
      if (!(node instanceof ObjectNode entry)) throw invalid();
      ObjectNode task = entry.has("task") ? object(entry, "task") : entry;
      if (jobKey.equals(text(task, "taskKey"))) matches.add(entry);
    }
    if (matches.size() != 1) throw invalid();
    ObjectNode entry = matches.get(0);
    ObjectNode task = entry.has("task") ? object(entry, "task") : entry;
    if (!"BUILD".equals(text(task, "kind"))) return;
    if (isProtectedScopedCorrectionPlan(historicalPlan) || isNativeRelationReplacementPlan(historicalPlan))
      RefinementTaskPlan.fromScopedRelationTask(entry);
    JsonNode slots = entry.get("targetSlots");
    if (slots != null) {
      if (!(slots instanceof ObjectNode values) || values.isEmpty()) throw invalid();
      var iterator = values.fields();
      while (iterator.hasNext()) {
        var item = iterator.next();
        if (item.getKey().isBlank() || !(item.getValue() instanceof ObjectNode slot)) throw invalid();
        requireFields(slot, Set.of("targetRef", "facet", "requestedKinds", "sourceRoles"));
        if (!slot.path("requestedKinds").isArray() || !slot.path("sourceRoles").isObject()) throw invalid();
        if (alternateNativeTargetMatches(goal, object(slot, "targetRef"), object(slot, "facet"))) throw invalid();
      }
    }
    for (JsonNode node : array(task, "candidateMenu")) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      ObjectNode facet = object(candidate, "record");
      for (JsonNode target : array(candidate, "sourceFacets")) {
        if (!(target instanceof ObjectNode typed)) throw invalid();
        if (alternateNativeTargetMatches(goal, typed, facet)) throw invalid();
      }
    }
  }

  private static boolean alternateNativeTargetMatches(
      org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal goal,
      ObjectNode target, ObjectNode facet) {
    requireFields(target, Set.of("sourceKind", "taskRef", "category", "path", "responseFingerprint"));
    String sourceKind = text(target, "sourceKind");
    String taskRef = text(target, "taskRef");
    String category = text(target, "category");
    String path = text(target, "path");
    requireHash(text(target, "responseFingerprint"));
    return CURRENT_CANONICAL_RECORD.equals(sourceKind)
        && goal.originalRecord().taskRef().equals(taskRef)
        && goal.originalRecord().category().equals(category)
        && goal.originalRecord().path().equals(path)
        && goal.originalRecordHash("canonicalPreimageSha256")
            .equals(sha256(CANONICAL.encodeCanonical(facet).copyToByteArray()));
  }

  private static boolean nativeHistoryTargetMatches(
      org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal goal,
      JsonNode target, JsonNode facet) {
    return target.isObject() && facet.isObject()
        && CURRENT_CANONICAL_RECORD.equals(target.path("sourceKind").asText())
        && goal.originalRecord().taskRef().equals(target.path("taskRef").asText())
        && goal.originalRecord().category().equals(target.path("category").asText())
        && goal.originalRecord().path().equals(target.path("path").asText())
        && goal.originalRecordHash("responseFingerprint").equals(target.path("responseFingerprint").asText())
        && goal.originalRecordHash("canonicalPreimageSha256").equals(sha256(CANONICAL.encodeCanonical(facet).copyToByteArray()));
  }

  private static String nativeHistoryIdentity(AnalysisRunId runId, String taskKey, String slot) {
    return runId.value() + "\n" + taskKey + "\n" + slot;
  }

  /** Reopens all claimed old BUILD attempts without writing record-ledger events. */
  private static List<org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.HistoricalAttempt>
      verifyNativeHistory(Configuration configuration, OpenedStores stores, VerifiedNativeOriginal original,
          ObjectNode currentFrozen, SelectedSourceBasis basis) throws IOException {
    requireCompleteNativeHistory(configuration, stores, original, currentFrozen, basis);
    var goal = original.goal();
    List<org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.HistoricalAttempt> verified = new ArrayList<>();
    ObjectNode currentBudget = object(object(currentFrozen, "orchestration"), "budget");
    for (var attempt : goal.historicalAttempts()) {
      if (attempt.priorRunId().equals(original.originalRunId())) throw invalid();
      PersistedAnalysisRunRequest saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), attempt.priorRunId());
      AnalysisRunRequest request = saved.request();
      if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || !basis.equals(request.selectedSourceBasis()) || request.ontologyInputs().scopeSelection() == null
          || !goal.scopeReceiptSha256().equals(request.ontologyInputs().scopeSelection().receiptSha256())) throw invalid();
      ObjectNode frozen = reopenHistoricalConfiguration(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
      if (!PROTECTED_SCOPED_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"))
          || !sameNativeCanonical(object(frozen, "sourceBasis"), sourceBasisNode(basis))) throw invalid();
      ObjectNode execution = object(frozen, "refinementExecution");
      ObjectNode plan = object(execution, "plan");
      if (!isProtectedScopedCorrectionPlan(plan)
          || !attempt.frozenPlanSha256().equals(text(execution, "planSha256"))
          || !attempt.frozenPlanSha256().equals(sha256(CANONICAL.encodeCanonical(plan).copyToByteArray()))
          || !goal.originalCheckpoint().equals(OntologyPublicationSupport.metadataModuleReference(object(plan, "baseCatalogCheckpoint")))
          || !sameNativeCanonical(array(object(plan, "scope"), "taskRefs"), array(object(currentFrozen, "selectedScope"), "taskRefs"))) throw invalid();
      ObjectNode verifiedScope = object(execution, "verifiedScope");
      if (!goal.scopeReceiptSha256().equals(text(verifiedScope, "receiptSha256"))
          || !sameNativeCanonical(array(verifiedScope, "finalTaskRefs"), array(object(currentFrozen, "selectedScope"), "taskRefs"))) throw invalid();
      for (String field : List.of("cohortId", "sourceBasisSha256", "completeGeneratedEntryIds", "maxStarts", "cohortMaxConcurrency"))
        if (!sameNativeCanonical(verifiedScope.get(field), currentBudget.get(field))) throw invalid();
      List<RefinementTaskPlan> matching = new ArrayList<>();
      for (JsonNode row : array(plan, "tasks")) {
        RefinementTaskPlan candidate = RefinementTaskPlan.fromScopedRelationTask(row);
        if (attempt.taskKey().equals(text(candidate.task(), "taskKey"))) matching.add(candidate);
      }
      if (matching.size() != 1) throw invalid();
      RefinementTaskPlan planned = matching.get(0);
      ObjectNode task = planned.task();
      ObjectNode slots = planned.targetSlots();
      if (!"BUILD".equals(text(task, "kind")) || !slots.has(attempt.targetSlot())) throw invalid();
      ObjectNode slot = object(slots, attempt.targetSlot());
      requireFields(slot, Set.of("targetRef", "facet", "requestedKinds", "sourceRoles"));
      ObjectNode target = object(slot, "targetRef");
      requireFields(target, Set.of("sourceKind", "taskRef", "category", "path", "responseFingerprint"));
      if (!CURRENT_CANONICAL_RECORD.equals(text(target, "sourceKind"))
          || !goal.originalRecord().taskRef().equals(text(target, "taskRef"))
          || !goal.originalRecord().category().equals(text(target, "category"))
          || !goal.originalRecord().path().equals(text(target, "path"))
          || !goal.originalRecordHash("responseFingerprint").equals(text(target, "responseFingerprint"))
          || !goal.originalRecordHash("canonicalPreimageSha256").equals(
              sha256(CANONICAL.encodeCanonical(object(slot, "facet")).copyToByteArray()))) throw invalid();
      int candidateMatches = 0;
      for (JsonNode candidate : array(task, "candidateMenu")) {
        JsonNode facets = candidate.path("sourceFacets");
        if (facets.isArray() && facets.size() == 1 && sameNativeCanonical(facets.get(0), target)
            && sameNativeCanonical(candidate.path("record"), slot.path("facet"))) candidateMatches++;
      }
      if (candidateMatches != 1) throw invalid();
      PrivateModelJobResultStore privateStore = new PrivateModelJobResultStore(
          configuration.journalDirectory(), attempt.priorRunId(), "ontology-refinement");
      ObjectNode started = privateStore.readOntologyStarted(attempt.taskKey()).orElseThrow(OntologyConfiguredRuntime::invalid);
      ObjectNode outcome = privateStore.readOntologyOutcome(attempt.taskKey()).orElseThrow(OntologyConfiguredRuntime::invalid);
      var raw = privateStore.readOntologyRaw(attempt.taskKey()).orElseThrow(OntologyConfiguredRuntime::invalid);
      ObjectNode metadata = object(outcome, "metadata");
      ObjectNode recordedRequest = object(outcome, "request");
      if (!attempt.startedSha256().equals(sha256(CANONICAL.encodeCanonical(started).copyToByteArray()))
          || !attempt.outcomeSha256().equals(sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()))
          || !"ontology-refinement-started-v1".equals(text(started, "schemaVersion"))
          || !"BUILD".equals(text(started, "kind")) || !attempt.taskKey().equals(text(started, "taskKey"))
          || !attempt.inputFingerprint().equals(text(started, "inputFingerprint"))
          || !"BUILD".equals(text(outcome, "kind")) || !attempt.taskKey().equals(text(outcome, "taskKey"))
          || !attempt.inputFingerprint().equals(text(metadata, "inputFingerprint"))
          || !sameNativeCanonical(task, object(metadata, "frozenTask"))
          || !sameNativeCanonical(object(task, "modelConfiguration"), object(metadata, "modelConfiguration"))
          || !sameNativeCanonical(slots, object(object(metadata, "sourceMap"), "targetSlots"))
          || !sameNativeCanonical(task, object(object(metadata, "sourceMap"), "refinementTask"))
          || !text(started, "providerBindingKey").equals(text(metadata, "providerBindingKey"))
          || !text(started, "quotaScope").equals(text(metadata, "quotaScope"))
          || !metadata.path("requestStarted").asBoolean(false) || !metadata.path("requestEnded").asBoolean(false)
          || raw.status() != StructuredModelRawCapture.Status.COMPLETE || raw.capturedUtf8() == null
          || !attempt.rawSha256().equals(sha256(raw.capturedUtf8().copyToByteArray()))
          || !sameNativeCanonical(CANONICAL.parseStrictJson(raw.capturedUtf8()), outcome.get("response"))) throw invalid();
      requireFields(recordedRequest, Set.of("schemaVersion", "taskId", "taskKind", "systemInstructions", "inputBase64",
          "schemaBase64", "maxOutputBytes", "presentedUtf8Bytes"));
      if (!"ontology-refinement-request-v1".equals(text(recordedRequest, "schemaVersion"))
          || !attempt.taskKey().equals(text(recordedRequest, "taskId")) || !"BUILD".equals(text(recordedRequest, "taskKind"))) throw invalid();
      ObjectNode fingerprint = recordedRequest.deepCopy();
      fingerprint.remove(List.of("schemaVersion", "presentedUtf8Bytes"));
      fingerprint.set("modelConfiguration", object(task, "modelConfiguration").deepCopy());
      fingerprint.set("frozenTask", task.deepCopy());
      if (!attempt.inputFingerprint().equals(sha256(CANONICAL.encodeCanonical(fingerprint).copyToByteArray()))) throw invalid();
      JsonNode input;
      try { input = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(text(recordedRequest, "inputBase64")))); }
      catch (IllegalArgumentException malformed) { throw invalid(); }
      ObjectNode presentedSlots = slots.deepCopy();
      presentedSlots.fields().forEachRemaining(entry -> ((ObjectNode) entry.getValue()).remove("targetRef"));
      if (!sameNativeCanonical(input.path("targetSlots"), presentedSlots)
          || !sameNativeCanonical(input.path("candidates"), task.path("candidateMenu"))) throw invalid();
      verified.add(attempt);
    }
    return List.copyOf(verified);
  }

  private static byte[] sourceMenu(
      Configuration configuration, OpenedStores stores, AnalysisRunId runId, String taskRef)
      throws IOException {
    PersistedAnalysisRunRequest saved =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId);
    if (saved.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS)
      throw invalid();
    FrozenConfiguration frozen =
        reopenFrozen(
            configuration, saved.request().ontologyInputs().modelExecutionConfigurationRef());
    byte[] bytes =
        readBytes(
            canonicalFile(
                text(object(object(frozen.document(), "normalizedConfig"), "policies"), "output")));
    CanonicalArtifactPolicyRegistry registry;
    try {
      registry = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(bytes), CANONICAL);
    } catch (RuntimeException failure) {
      throw invalid();
    }
    CanonicalModuleArtifactStore sourceMenuModules = saved.request().ontologyInputs().scopeSelection() != null
        && !saved.request().ontologyInputs().scopeSelection().prerequisiteRuns().isEmpty()
        ? scopedPrerequisiteStore(configuration, stores, List.of(runId), saved.request().selectedSourceBasis())
        : new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, registry, STORE_LIMITS);
    return sourceMenu(
        configuration,
        stores,
        runId,
        taskRef,
        sourceMenuModules);
  }

  private static byte[] sourceMenu(
      Configuration configuration,
      OpenedStores stores,
      AnalysisRunId runId,
      String taskRef,
      CanonicalModuleArtifactStore publicationModules)
      throws IOException {
    PersistedAnalysisRunRequest saved =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId);
    AnalysisRunRequest request = saved.request();
    if (saved.analysisRun().lifecycleState()
            != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS)
      throw invalid();
    OntologyRunInputs inputs = request.ontologyInputs();
    if (inputs.operation() != OntologyRunInputs.Operation.CATALOG
        || inputs.firstRoundCheckpoint() != null
        || inputs.scopeSelection() == null) throw invalid();
    AnalysisRunOutput output =
        RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), runId)
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    var ontology = output.ontologyOutput();
    if (ontology == null
        || ontology.kind()
            != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || ontology.singleCheckpoint() != null
        || ontology.catalogCheckpoint() == null
        || !(ontology.catalogCheckpoint().address()
            instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || !runId.equals(address.runId())
        || !request.selectedSourceBasis().equals(ontology.sourceBasis())
        || !inputs.manifestFingerprint().equals(ontology.manifestFingerprint())
        || !inputs.evidenceInput().step05Reference().equals(ontology.evidencePublication()))
      throw invalid();
    FrozenConfiguration frozen =
        reopenFrozen(configuration, inputs.modelExecutionConfigurationRef());
    if (!isStandardScopedVersion(frozen.kind())
        || !frozen.document().get("refinementExecution").isNull()
        || !object(frozen.document(), "sourceBasis")
            .equals(sourceBasisNode(request.selectedSourceBasis()))
        || !sameFrozenProfile(object(frozen.document(), "profile"), inputs.profile())
        || !array(object(frozen.document(), "selectedScope"), "taskRefs")
            .equals(
                ONTOLOGY_CODEC.requestJson(request).path("ontologyInputs").path("selectedTaskRefs"))
        || !text(
                object(object(frozen.document(), "orchestration"), "identity"),
                "scopeReceiptSha256")
            .equals(inputs.scopeSelection().receiptSha256())
        || !scopedKindNode(inputs.scopeSelection().readingKind())
            .equals(object(frozen.document(), "orchestration").get("readingKind"))
        || !OntologyRuntimeCodec.prerequisiteRunsToJson(inputs.scopeSelection().prerequisiteRuns())
            .equals(array(object(frozen.document(), "orchestration"), "prerequisiteRuns"))
        || !"CATALOG".equals(text(object(frozen.document(), "selectedScope"), "operation"))
        || !text(object(frozen.document(), "manifest"), "fingerprint")
            .equals(inputs.manifestFingerprint())) throw invalid();
    var verified =
        reopenRefinementScopedBase(
            configuration,
            publicationModules,
            stores,
            ontology.catalogCheckpoint(),
            request.selectedSourceBasis(),
            inputs.scopeSelection());
    var selection = verified.verifiedScopedSelection();
    if (selection == null
        || !OntologyUsePublicationContract.isCompleteScopedProducer(verified.moduleVersion())
        || !verified.checkpoint().equals(ontology.catalogCheckpoint())
        || !verified.sourceBasis().equals(request.selectedSourceBasis())
        || !verified.evidencePublication().equals(ontology.evidencePublication())
        || !controlsNode(verified.controls()).equals(object(frozen.document(), "outputControls"))
        || !selection.scopeReceiptSha256().equals(inputs.scopeSelection().receiptSha256())
        || !selection.finalTaskRefs().equals(inputs.selectedTaskRefs().stream().sorted().toList())
        || !selection.stageTaskRefs().contains(taskRef)
        || !verified
            .manifest()
            .canonicalSha256()
            .equals(text(object(frozen.document(), "useExecution"), "useManifestSha256")))
      throw invalid();
    var matching =
        verified.publishedOutcomes().stream()
            .filter(outcome -> taskRef.equals(outcome.taskRef()))
            .toList();
    if (matching.size() != 1
        || matching.get(0).kind() == OntologyUseKind.LOCAL
        || matching.get(0).kind() != verified.manifest().task(taskRef).kind()) throw invalid();
    var outcome = matching.get(0);
    ObjectNode menu = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementSourceMenu.compile(
        ontology.catalogCheckpoint(), request.selectedSourceBasis(), selection, outcome, taskRef,
        verified.manifest().sourceKey(), reopenRefinementSourceTexts(stores, request.selectedSourceBasis()));
    return CANONICAL.encodeCanonical(menu).copyToByteArray();
  }

  private static CanonicalModuleArtifactStore refinementBaseModulesForArtifact(
      Configuration configuration, OpenedStores stores, AnalysisRunId runId) throws IOException {
    PersistedAnalysisRunRequest persisted =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId);
    if (persisted.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) {
      throw invalid();
    }
    FrozenConfiguration frozen =
        reopenFrozen(
            configuration, persisted.request().ontologyInputs().modelExecutionConfigurationRef());
    if (frozen.kind() != FrozenConfigurationKind.LEGACY_CATALOG_REFINEMENT
        && frozen.kind() != FrozenConfigurationKind.REVIEWED_SUPPLEMENT_REFINEMENT
        && frozen.kind() != FrozenConfigurationKind.PROTECTED_RECORD_CORRECTION
        && !((frozen.kind() == FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW || frozen.kind() == FrozenConfigurationKind.REVIEWED_SCOPED_BUSINESS_VIEW
                || frozen.kind() == FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT || frozen.kind() == FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION)
            && !frozen.document().path("refinementExecution").isNull()
            && frozen.document().path("refinementExecution").isObject()
            && frozen.document().path("upstreamRefs").path("baseCatalogCheckpoint").isObject())) {
      return stores.outputModules();
    }
    ObjectNode policy =
        object(object(frozen.document(), "refinementExecution"), "baseOutputPolicy");
    return reopenFrozenBaseOutputModules(configuration, stores, policy);
  }

  /**
   * Supplies only the prior run's frozen output-policy store for a v6 protected reader. The reader
   * still authenticates the v4/v5 receipts and raw linkage itself; this handoff never broadens
   * ordinary artifact reads or substitutes a current policy registry.
   */
  private static CanonicalModuleArtifactStore protectedPriorModulesForArtifact(
      Configuration configuration, OpenedStores stores, AnalysisRunId runId) throws IOException {
    PersistedAnalysisRunRequest persisted =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId);
    if (persisted.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) {
      throw invalid();
    }
    FrozenConfiguration frozen =
        reopenFrozen(
            configuration, persisted.request().ontologyInputs().modelExecutionConfigurationRef());
    if (frozen.kind() != FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW
        || frozen.document().path("refinementExecution").isMissingNode()
        || !frozen.document().path("refinementExecution").isObject()) {
      return stores.outputModules();
    }
    ObjectNode plan = object(object(frozen.document(), "refinementExecution"), "plan");
    JsonNode policyNode = plan.get("recordCorrectionPolicy");
    if (!(policyNode instanceof ObjectNode policyReference)) return stores.outputModules();
    OntologyRecordCorrectionPolicy policy =
        readRecordCorrectionPolicy(
            RefinementFileReference.fromNullable(policyReference, "record correction policy"),
            persisted.request().selectedSourceBasis(),
            true);
    if (policy.targets().size() != 1 || policy.targets().get(0).originalBuildReceipt() == null) {
      throw invalid();
    }
    AnalysisRunId priorRunId =
        AnalysisRunId.parse(policy.targets().get(0).originalBuildReceipt().priorRunId());
    PersistedAnalysisRunRequest prior =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), priorRunId);
    if (prior.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !prior
            .request()
            .selectedSourceBasis()
            .equals(persisted.request().selectedSourceBasis())) {
      throw invalid();
    }
    FrozenConfiguration priorFrozen =
        reopenFrozen(
            configuration, prior.request().ontologyInputs().modelExecutionConfigurationRef());
    if (priorFrozen.kind() != FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW) throw invalid();
    ObjectNode priorPolicies =
        object(object(priorFrozen.document(), "normalizedConfig"), "policies");
    String priorOutputPath = text(priorPolicies, "output");
    byte[] priorPolicyBytes = readBytes(canonicalFile(priorOutputPath));
    CanonicalArtifactPolicyRegistry priorRegistry;
    try {
      priorRegistry =
          CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(priorPolicyBytes), CANONICAL);
    } catch (RuntimeException invalidPolicy) {
      throw invalid();
    }
    if (!referenceNode(
            new ArtifactReference(
                priorRegistry.reference().artifactId(), priorRegistry.reference().sha256()))
        .equals(
            object(
                object(priorFrozen.document(), "outputControls"), "artifactPolicyRegistryRef"))) {
      throw invalid();
    }
    return new FileSystemCanonicalModuleArtifactStore(
        stores.store(), CANONICAL, priorRegistry, STORE_LIMITS);
  }

  private static CanonicalModuleArtifactStore reopenFrozenBaseOutputModules(
      Configuration configuration, OpenedStores stores, ObjectNode policy) throws IOException {
    return reopenFrozenBaseOutputModules(configuration.journalDirectory(), stores, policy);
  }

  private static CanonicalModuleArtifactStore reopenFrozenBaseOutputModules(
      Path journalDirectory, OpenedStores stores, ObjectNode policy) throws IOException {
    validateBaseOutputPolicy(policy);
    String snapshotFile = text(policy, "snapshotFile");
    Path snapshot = journalDirectory.resolve(snapshotFile);
    Path expectedDirectory = journalDirectory.resolve(BASE_OUTPUT_POLICY_DIRECTORY);
    if (!snapshot.normalize().equals(snapshot)
        || !snapshot.getParent().equals(expectedDirectory)
        || !Files.isRegularFile(snapshot, LinkOption.NOFOLLOW_LINKS)
        || Files.isSymbolicLink(snapshot)) {
      throw invalid();
    }
    byte[] bytes = Files.readAllBytes(snapshot);
    if (!sha256(bytes).equals(text(policy, "sha256"))) throw invalid();
    CanonicalArtifactPolicyRegistry registry;
    try {
      registry = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(bytes), CANONICAL);
    } catch (RuntimeException invalid) {
      throw invalid();
    }
    ObjectNode expectedReference = object(policy, "artifactPolicyRegistryRef");
    ObjectNode actualReference =
        referenceNode(
            new ArtifactReference(
                registry.reference().artifactId(), registry.reference().sha256()));
    if (!expectedReference.equals(actualReference)) throw invalid();
    return new FileSystemCanonicalModuleArtifactStore(
        stores.store(), CANONICAL, registry, STORE_LIMITS);
  }

  /** Resolves only saved scoped publications in the explicitly selected prerequisite closure. */
  private static CanonicalModuleArtifactStore scopedPrerequisiteStore(
      Configuration configuration, OpenedStores stores, List<AnalysisRunId> runIds,
      SelectedSourceBasis basis) throws IOException {
    Map<ModulePublicationReference, CanonicalModuleArtifactStore> routes = new LinkedHashMap<>();
    Set<AnalysisRunId> visiting = new LinkedHashSet<>();
    Set<AnalysisRunId> visited = new LinkedHashSet<>();
    for (AnalysisRunId runId : runIds)
      bindScopedPolicy(configuration, stores, runId, null, basis, routes, visiting, visited);
    return new CanonicalModuleArtifactStore() {
      @Override public org.sourceanalysis.app.artifact.InstalledModulePublication install(
          org.sourceanalysis.app.artifact.ModuleInstallRequest request) {
        return stores.outputModules().install(request);
      }
      @Override public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy resolveArtifactPolicy(
          org.sourceanalysis.app.artifact.ArtifactPolicyKey key) {
        return stores.outputModules().resolveArtifactPolicy(key);
      }
      @Override public org.sourceanalysis.app.artifact.ReopenedModulePublication reopen(
          ModulePublicationReference reference) {
        CanonicalModuleArtifactStore selected = routes.get(reference);
        if (selected == null) throw invalid();
        return selected.reopen(reference);
      }
    };
  }

  private static void bindScopedPolicy(
      Configuration configuration, OpenedStores stores, AnalysisRunId runId,
      ModulePublicationReference expected, SelectedSourceBasis basis,
      Map<ModulePublicationReference, CanonicalModuleArtifactStore> routes,
      Set<AnalysisRunId> visiting, Set<AnalysisRunId> visited) throws IOException {
    if (visited.contains(runId)) {
      if (expected != null && !routes.containsKey(expected)) throw invalid();
      return;
    }
    if (!visiting.add(runId)) throw invalid();
    PersistedAnalysisRunRequest saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), runId);
    AnalysisRunRequest request = saved.request();
    if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !basis.equals(request.selectedSourceBasis()) || request.ontologyInputs().scopeSelection() == null) throw invalid();
    OntologyRunInputs inputs = request.ontologyInputs();
    FrozenConfiguration frozen = reopenFrozen(configuration, inputs.modelExecutionConfigurationRef());
    if ((!isStandardScopedVersion(frozen.kind()) && !isAffectedVersion(frozen.kind()))
        || !sameNativeCanonical(object(frozen.document(), "sourceBasis"), sourceBasisNode(basis))
        || !inputs.manifestFingerprint().equals(text(object(frozen.document(), "manifest"), "fingerprint"))
        || !sameNativeCanonical(array(object(frozen.document(), "selectedScope"), "taskRefs"),
            ONTOLOGY_CODEC.requestJson(request).path("ontologyInputs").path("selectedTaskRefs"))
        || !inputs.scopeSelection().receiptSha256().equals(text(object(object(frozen.document(), "orchestration"), "identity"), "scopeReceiptSha256"))
        || !sameNativeCanonical(OntologyRuntimeCodec.prerequisiteRunsToJson(inputs.scopeSelection().prerequisiteRuns()),
            array(object(frozen.document(), "orchestration"), "prerequisiteRuns"))) throw invalid();
    AnalysisRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), runId)
        .orElseThrow(OntologyConfiguredRuntime::invalid);
    var ontology = output.ontologyOutput();
    if (ontology == null || !basis.equals(ontology.sourceBasis())
        || (inputs.operation() == OntologyRunInputs.Operation.SINGLE
            ? ontology.kind() != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE
            : ontology.kind() != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG)
        || !inputs.evidenceInput().step05Reference().equals(ontology.evidencePublication())
        || !inputs.manifestFingerprint().equals(ontology.manifestFingerprint())) throw invalid();
    ModulePublicationReference reference = inputs.operation() == OntologyRunInputs.Operation.SINGLE
        ? ontology.singleCheckpoint() : ontology.catalogCheckpoint();
    if (reference == null || (expected != null && !expected.equals(reference))
        || !(reference.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || !runId.equals(address.runId())) throw invalid();
    byte[] bytes = readBytes(canonicalFile(text(object(object(frozen.document(), "normalizedConfig"), "policies"), "output")));
    CanonicalArtifactPolicyRegistry registry = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(bytes), CANONICAL);
    if (!sameNativeCanonical(referenceNode(new ArtifactReference(registry.reference().artifactId(), registry.reference().sha256())),
        object(object(frozen.document(), "outputControls"), "artifactPolicyRegistryRef"))) throw invalid();
    if (routes.putIfAbsent(reference, new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, registry, STORE_LIMITS)) != null) throw invalid();
    for (var prior : inputs.scopeSelection().prerequisiteRuns())
      bindScopedPolicy(configuration, stores, prior.runId(), prior.checkpoint(), basis, routes, visiting, visited);
    visiting.remove(runId);
    visited.add(runId);
  }

  /** Reconstructs the finite canonical adoption from authenticated source and private captures. */
  private static ConfiguredNativeAdoptionVerifier.Verified verifyNativeAdoption(
      Configuration configuration, OpenedStores stores, ObjectNode plan, ObjectNode adoption)
      throws IOException {
    requireFields(adoption, Set.of("schemaVersion", "decisionId", "decision", "author", "reason",
        "sourceBasisSha256", "scopeReceiptSha256", "baseCheckpoint", "proposalCheckpoint",
        "retainedParentCheckpoint", "target", "proposal", "allowedFacets", "witnesses"));
    if (!"ontology-native-canonical-relation-adoption-v1".equals(text(adoption, "schemaVersion"))) throw invalid();
    ModulePublicationReference base = moduleReference(object(adoption, "baseCheckpoint"));
    ModulePublicationReference proposalRef = moduleReference(object(adoption, "proposalCheckpoint"));
    if (!base.equals(moduleReference(object(plan, "baseCatalogCheckpoint")))
        || base.equals(proposalRef)
        || !(base.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress baseAddress)
        || !(proposalRef.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress proposalAddress)) throw invalid();
    PersistedAnalysisRunRequest baseSaved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), baseAddress.runId());
    PersistedAnalysisRunRequest proposalSaved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), proposalAddress.runId());
    AnalysisRunRequest baseRequest = baseSaved.request(), proposalRequest = proposalSaved.request();
    if (baseRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || proposalRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || baseRequest.ontologyInputs().scopeSelection() == null
        || proposalRequest.ontologyInputs().scopeSelection() == null
        || !baseRequest.selectedSourceBasis().equals(proposalRequest.selectedSourceBasis())
        || proposalRequest.ontologyInputs().scopeSelection().readingKind() != OntologyUseKind.REFERENCE
        || !baseRequest.ontologyInputs().scopeSelection().receiptSha256()
            .equals(proposalRequest.ontologyInputs().scopeSelection().receiptSha256())
        || !baseRequest.ontologyInputs().scopeSelection().prerequisiteRuns()
            .equals(proposalRequest.ontologyInputs().scopeSelection().prerequisiteRuns())
        || !baseRequest.ontologyInputs().selectedTaskRefs().equals(proposalRequest.ontologyInputs().selectedTaskRefs())
        || !baseRequest.ontologyInputs().evidenceInput().equals(proposalRequest.ontologyInputs().evidenceInput())) throw invalid();
    FrozenConfiguration proposalFrozen = reopenFrozen(configuration, proposalRequest.ontologyInputs().modelExecutionConfigurationRef());
    SelectedSourceBasis basis = baseRequest.selectedSourceBasis();
    if (!text(adoption, "sourceBasisSha256").equals(sha256(CANONICAL.encodeCanonical(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis)).copyToByteArray()))
        || !text(adoption, "scopeReceiptSha256").equals(baseRequest.ontologyInputs().scopeSelection().receiptSha256())) throw invalid();
    CanonicalModuleArtifactStore sourceModules = scopedPrerequisiteStore(configuration, stores,
        List.of(baseAddress.runId(), proposalAddress.runId()), basis);
    var reader = new OntologyCheckpointReader(sourceModules, stores.evidenceSteps(), refinementSourceReader(stores));
    var original = reader.reopenScopedCatalog(base, basis);
    var proposal = reader.reopenScopedCatalog(proposalRef, basis);
    OntologyRunOutput originalOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), baseAddress.runId())
        .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
    OntologyRunOutput proposalOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), proposalAddress.runId())
        .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
    var claimsReader = new OntologyArtifactReader(sourceModules, stores.evidenceSteps(), sourceModules, refinementSourceReader(stores));
    claimsReader.verifyScopedCatalogOutputClaims(originalOutput, original);
    claimsReader.verifyScopedCatalogOutputClaims(proposalOutput, proposal);
    if (!original.manifest().canonicalSha256().equals(proposal.manifest().canonicalSha256())
        || !original.prerequisiteRuns().equals(proposal.prerequisiteRuns())
        || !original.verifiedScopedSelection().scopeReceiptSha256().equals(proposal.verifiedScopedSelection().scopeReceiptSha256())
        || !original.verifiedScopedSelection().finalTaskRefs().equals(proposal.verifiedScopedSelection().finalTaskRefs())) throw invalid();
    ObjectNode scope = object(plan, "scope"), budget = object(plan, "budget");
    var typedScope = new OntologyRefinementInput.Scope(text(scope, "fingerprint"), strictSortedStrings(array(scope, "taskRefs")));
    var typedBudget = new OntologyRefinementInput.Budget(text(plan, "planId"), positiveInt(budget, "maxStarts"), positiveInt(budget, "maxConcurrency"), 0);
    OntologyRefinementInput input;
    OntologyRefinementInput.EffectiveCatalog effective;
    OntologyRunOutput inheritedOutput = originalOutput;
    org.sourceanalysis.app.artifact.ModuleReceipt retainedReceipt = null;
    if (adoption.get("retainedParentCheckpoint").isNull()) {
      input = OntologyRefinementInput.readScopedCatalog(original, typedScope, typedBudget);
      effective = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay.apply(input, List.of());
    } else {
      ModulePublicationReference parentRef = moduleReference(object(adoption, "retainedParentCheckpoint"));
      if (!(parentRef.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress parentAddress)) throw invalid();
      PersistedAnalysisRunRequest parentSaved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), parentAddress.runId());
      AnalysisRunRequest parentRequest = parentSaved.request();
      if (parentSaved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
          || parentRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || !basis.equals(parentRequest.selectedSourceBasis())
          || parentRequest.ontologyInputs().scopeSelection() == null
          || !baseRequest.ontologyInputs().selectedTaskRefs().equals(parentRequest.ontologyInputs().selectedTaskRefs())
          || !baseRequest.ontologyInputs().scopeSelection().receiptSha256().equals(parentRequest.ontologyInputs().scopeSelection().receiptSha256())
          || !baseRequest.ontologyInputs().scopeSelection().prerequisiteRuns().equals(parentRequest.ontologyInputs().scopeSelection().prerequisiteRuns())
          || !baseRequest.ontologyInputs().evidenceInput().equals(parentRequest.ontologyInputs().evidenceInput())
          || !baseRequest.ontologyInputs().manifestFingerprint().equals(parentRequest.ontologyInputs().manifestFingerprint())) throw invalid();
      AnalysisRunOutput savedParentOutput = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), parentAddress.runId())
          .orElseThrow(OntologyConfiguredRuntime::invalid);
      OntologyRunOutput parentOutput = savedParentOutput.ontologyOutput();
      if (parentOutput == null || parentOutput.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
          || !parentRef.equals(parentOutput.catalogCheckpoint()) || !basis.equals(parentOutput.sourceBasis())
          || !parentOutput.evidencePublication().equals(original.evidencePublication())
          || !parentOutput.manifestFingerprint().equals(original.manifest().oldManifestFingerprint())) throw invalid();
      FrozenConfiguration parentFrozen = reopenFrozen(configuration, parentRequest.ontologyInputs().modelExecutionConfigurationRef());
      if ((parentFrozen.kind() != FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT && parentFrozen.kind() != FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION)
          || !sameNativeCanonical(object(parentFrozen.document(), "sourceBasis"), sourceBasisNode(basis))
          || !base.equals(moduleReference(object(object(parentFrozen.document(), "upstreamRefs"), "baseCatalogCheckpoint")))
          || !sameNativeCanonical(array(object(parentFrozen.document(), "selectedScope"), "taskRefs"), array(scope, "taskRefs"))) throw invalid();
      byte[] policyBytes = readBytes(canonicalFile(text(object(object(parentFrozen.document(), "normalizedConfig"), "policies"), "output")));
      CanonicalArtifactPolicyRegistry parentRegistry = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(policyBytes), CANONICAL);
      if (!sameNativeCanonical(referenceNode(new ArtifactReference(parentRegistry.reference().artifactId(), parentRegistry.reference().sha256())),
          object(object(parentFrozen.document(), "outputControls"), "artifactPolicyRegistryRef"))) throw invalid();
      CanonicalModuleArtifactStore parentModules = new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, parentRegistry, STORE_LIMITS);
      var parentReader = new OntologyArtifactReader(parentModules, stores.evidenceSteps(), sourceModules, refinementSourceReader(stores));
      var parent = parentReader.openScopedRefinementParent(parentRef);
      parentReader.read(parentAddress.runId(), savedParentOutput, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE, Integer.MAX_VALUE);
      input = parent.input();
      effective = parent.effectiveCatalog();
      inheritedOutput = parentOutput;
      if (!input.scope().equals(typedScope)
          || !sameNativeCanonical(input.toJson(), OntologyRefinementInput.readScopedCatalog(original, input.scope(), input.budget()).toJson())) throw invalid();
      retainedReceipt = parentModules.reopen(parentRef).receipt();
    }
    ObjectNode proposalWire = object(adoption, "proposal");
    requireFields(proposalWire, Set.of("kind", "taskRef", "responseFingerprint", "canonicalResponseSha256",
        "inputFingerprint", "sourceMapSha256", "recordPath", "programResolutionSha256"));
    String taskRef = text(proposalWire, "taskRef");
    if (!baseRequest.ontologyInputs().selectedTaskRefs().contains(taskRef)
        || !proposal.verifiedScopedSelection().stageTaskRefs().contains(taskRef)
        || proposal.manifest().task(taskRef).kind() != OntologyUseKind.REFERENCE) throw invalid();
    var outcomes = proposal.publishedOutcomes().stream().filter(o -> taskRef.equals(o.taskRef())).toList();
    if (outcomes.size() != 1) throw invalid();
    var published = outcomes.get(0);
    String jobKey = sha256(taskRef.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    var journal = new PrivateModelJobResultStore(configuration.journalDirectory(), proposalAddress.runId(), "ontology-entry-pair");
    ObjectNode started = journal.readOntologyStarted(jobKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    ObjectNode outcomeWire = journal.readOntologyOutcome(jobKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    var raw = journal.readOntologyRaw(jobKey).orElseThrow(OntologyConfiguredRuntime::invalid);
    var outcome = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(outcomeWire);
    ObjectNode verifiedFeedback = null;
    if (proposalFrozen.kind() == FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION) {
      ObjectNode orchestration = object(proposalFrozen.document(), "orchestration");
      var goal = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.parse(
          object(orchestration, "nativeReferenceRecordCorrectionGoal"));
      ObjectNode target = object(adoption, "target");
      if (!goal.originalCheckpoint().equals(base) || !goal.originalRecord().taskRef().equals(taskRef)
          || !goal.originalRecord().taskRef().equals(text(target, "taskRef"))
          || !goal.originalRecord().category().equals(text(target, "category"))
          || !goal.originalRecord().path().equals(text(target, "path"))
          || !goal.originalRecordHash("responseFingerprint").equals(text(target, "responseFingerprint"))) throw invalid();
      VerifiedNativeOriginal verifiedOriginal = verifyNativeOriginal(
          configuration, stores, goal, proposalFrozen.document(), basis);
      verifyNativeHistory(configuration, stores, verifiedOriginal, proposalFrozen.document(), basis);
      verifiedFeedback = verifyNativeCorrectionFeedback(configuration, stores, verifiedOriginal, proposalFrozen.document(), basis);
      journal.verifyOntologyNativeRecordCorrectionAnchor(goal.sourceBasisSha256(), goal.originalRecord().taskRef(),
          goal.originalRecord().category(), goal.originalRecord().path(), verifiedOriginal.originalReceiptSha256(),
          verifiedOriginal.stableIdentity());
      ObjectNode savedBudget = object(orchestration, "budget");
      var readingBinding = journal.bindOntologyReadingBudget(text(savedBudget, "sourceBasisSha256"),
          strictSortedStrings(array(savedBudget, "completeGeneratedEntryIds")), positiveInt(savedBudget, "maxStarts"),
          positiveInt(savedBudget, "cohortMaxConcurrency"));
      if (!readingBinding.cohortId().equals(text(savedBudget, "cohortId"))) throw invalid();
      ObjectNode physical = JsonNodeFactory.instance.objectNode();
      physical.put("runId", proposalAddress.runId().value());
      physical.put("phase", "ontologyEntryPair");
      physical.put("taskRef", taskRef);
      physical.put("fingerprint", published.inputFingerprint());
      journal.verifyCompletedOntologyReadingRecordStart(readingBinding, verifiedOriginal.stableIdentity(),
          sha256(CANONICAL.encodeCanonical(physical).copyToByteArray()));
      ObjectNode attempts = journal.ontologyRefinementRecordAttemptSnapshot(verifiedOriginal.stableIdentity(), 3);
      int matches = 0;
      for (JsonNode round : array(attempts, "occupiedRounds")) {
        if (!round.isIntegralNumber() || !round.canConvertToInt()) throw invalid();
        ObjectNode origin = journal.ontologyRefinementRecordAttemptOrigin(verifiedOriginal.stableIdentity(), round.intValue(), 3)
            .orElseThrow(OntologyConfiguredRuntime::invalid);
        if (proposalAddress.runId().value().equals(origin.path("runId").asText())
            && jobKey.equals(origin.path("taskKey").asText())
            && published.inputFingerprint().equals(origin.path("inputFingerprint").asText())) matches++;
      }
      if (matches != 1) throw invalid();
    }
    requireFields(started, Set.of("schemaVersion", "taskRef", "fingerprint", "providerBindingKey", "quotaScope", "maxAttempts"));
    ObjectNode metadata = outcome.completeMetadata();
    if (!"ontology-started-v1".equals(text(started, "schemaVersion"))
        || !taskRef.equals(text(started, "taskRef")) || !published.inputFingerprint().equals(text(started, "fingerprint"))
        || positiveInt(started, "maxAttempts") != 1
        || !text(started, "providerBindingKey").equals(text(metadata, "providerBindingKey"))
        || !text(started, "quotaScope").equals(text(metadata, "quotaScope"))
        || !metadata.path("requestStarted").asBoolean(false) || !metadata.path("requestEnded").asBoolean(false)
        || metadata.path("reused").asBoolean(true)
        || raw.status() != StructuredModelRawCapture.Status.COMPLETE || raw.capturedUtf8() == null
        || !sameNativeCanonical(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome.from(outcome).toJson(), published.toJson())
        || !sameNativeCanonical(CANONICAL.parseStrictJson(raw.capturedUtf8()), published.response().orElseThrow(OntologyConfiguredRuntime::invalid).toJson())
        || !sameNativeCanonical(object(outcome.preparedSnapshot(), "sourceMap"), published.sourceMap())) throw invalid();
    var prepared = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory
        .reopenCapturedReferenceRequest(proposal.manifest(), outcome.preparedSnapshot());
    JsonNode capturedFeedback = prepared.packet().input().get("correctionFeedback");
    if (verifiedFeedback == null ? capturedFeedback != null : !sameNativeCanonical(verifiedFeedback, capturedFeedback)) throw invalid();
    ObjectNode response = published.response().orElseThrow(OntologyConfiguredRuntime::invalid).toJson();
    var resolution = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
        .resolveReferenceV3(published.response().orElseThrow(OntologyConfiguredRuntime::invalid), published.sourceMap());
    if (!published.inputFingerprint().equals(text(proposalWire, "inputFingerprint"))
        || !published.responseFingerprint().equals(text(proposalWire, "responseFingerprint"))
        || !sha256(CANONICAL.encodeCanonical(response).copyToByteArray()).equals(text(proposalWire, "canonicalResponseSha256"))
        || !sha256(CANONICAL.encodeCanonical(published.sourceMap()).copyToByteArray()).equals(text(proposalWire, "sourceMapSha256"))
        || !sha256(CANONICAL.encodeCanonical(resolution.toJson()).copyToByteArray()).equals(text(proposalWire, "programResolutionSha256"))) throw invalid();
    List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    Set<String> required = Set.copyOf(proposal.manifest().task(taskRef).dependencyTaskRefs());
    for (var prior : proposal.verifiedPrerequisites()) for (var local : prior.publishedOutcomes()) {
      if (!required.contains(local.taskRef())) continue;
      ObjectNode validation = local.validation();
      List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef> refs = new ArrayList<>();
      for (JsonNode node : array(validation, "validReferenceCatalog")) {
        if (!(node instanceof ObjectNode ref)) throw invalid();
        requireFields(ref, Set.of("taskRef", "category", "path"));
        refs.add(new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef(text(ref, "taskRef"), text(ref, "category"), text(ref, "path")));
      }
      validation.remove(List.of("structureValid", "contractComplete", "semanticReviewState", "validReferenceCatalog", "admission"));
      snapshots.add(new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot(
          local.taskRef(), local.kind(), local.response().orElseThrow(OntologyConfiguredRuntime::invalid), validation, refs));
    }
    if (!snapshots.stream().map(s -> s.taskRef()).collect(java.util.stream.Collectors.toSet()).equals(required)) throw invalid();
    var prerequisites = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.of(snapshots);
    String outerProtocol = text(object(proposalFrozen.document(), "orchestration"), "modelProtocol");
    ReferenceReadingCapability reference = ReferenceReadingCapability.forScopedOrchestration(outerProtocol);
    if (reference.corroborationPrompt() != null) {
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceAuthority(
          proposal.manifest(), taskRef, prepared.packet().sourceMap(), prerequisites,
          reference.referenceProtocol(), prepared.packet().input());
    } else if (prepared.packet().sourceMap().has("referencePriorCorroboration")
        || !"ontology-use-input-v3".equals(prepared.packet().input().path("schemaVersion").asText())) {
      throw invalid();
    }
    var verifiedProposal = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedRelationReplacement.forNativeReference(
        proposal.manifest(), prepared, response, prerequisites, basis, reopenRefinementSourceTexts(stores, basis));
    var verifiedInputs = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedRelationReplacement.VerifiedReplacementInputs
        .forCanonicalRecord(input, effective, verifiedProposal);
    ObjectNode core = adoption.deepCopy();
    core.put("schemaVersion", "ontology-reviewed-relation-replacement-v1");
    core.remove(List.of("sourceBasisSha256", "scopeReceiptSha256", "baseCheckpoint", "proposalCheckpoint", "retainedParentCheckpoint"));
    object(core, "proposal").remove("programResolutionSha256");
    var replacement = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedRelationReplacement.verify(verifiedInputs, core);
    ObjectNode wrapper = JsonNodeFactory.instance.objectNode();
    wrapper.put("schemaVersion", "ontology-native-relation-adoption-catalog-v1");
    wrapper.set("effectiveCatalog", effective.toJson());
    wrapper.set("derivedView", org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView
        .projectWithReviewedRelations(input, effective, List.of(replacement)));
    wrapper.set("nativeRelationAdoption", adoption.deepCopy());
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    for (var descriptor : original.verifiedCheckpointReceipt().payloadArtifacts()) addNativeUpstream(upstream, descriptor);
    for (var descriptor : proposal.verifiedCheckpointReceipt().payloadArtifacts()) addNativeUpstream(upstream, descriptor);
    for (var descriptor : original.verifiedEvidenceReceipt().semanticArtifacts()) addNativeUpstream(upstream, descriptor);
    for (var descriptor : proposal.verifiedEvidenceReceipt().semanticArtifacts()) addNativeUpstream(upstream, descriptor);
    if (retainedReceipt != null) for (var descriptor : retainedReceipt.payloadArtifacts()) addNativeUpstream(upstream, descriptor);
    List<ArtifactReference> ordered = upstream.values().stream().sorted(
        java.util.Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value()).thenComparing(ref -> ref.sha256().value())).toList();
    return new ConfiguredNativeAdoptionVerifier.Verified(wrapper, ordered, inheritedOutput);
  }

  private static void addNativeUpstream(Map<String, ArtifactReference> upstream,
      org.sourceanalysis.app.artifact.ArtifactDescriptor descriptor) {
    ArtifactReference ref = new ArtifactReference(descriptor.artifactId(), descriptor.sha256());
    ArtifactReference previous = upstream.putIfAbsent(ref.artifactId().value(), ref);
    if (previous != null && !previous.equals(ref)) throw invalid();
  }

  private record ProtectedOriginalParent(
      OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRunOutput output, AnalysisRunRequest request, FrozenConfiguration frozen,
      CanonicalModuleArtifactStore parentModules, CanonicalModuleArtifactStore sourceModules) {}

  private record ProtectedCurrentParent(
      ModulePublicationReference reference, OntologyRefinementInput.EffectiveCatalog effective,
      ObjectNode derived, OntologyRunOutput output, AnalysisRunRequest request,
      CanonicalModuleArtifactStore modules) {}

  /** Per-verification state; no capability or cache is shared across executions. */
  private static final class ProtectedReplayContext {
    private final Map<ModulePublicationReference, ProtectedOriginalParent> origins = new LinkedHashMap<>();
    private final Set<ModulePublicationReference> visiting = new java.util.HashSet<>();
    private final Set<String> stableIdentities = new java.util.TreeSet<>();
  }

  private static ProtectedOriginalParent protectedOrigin(Configuration configuration, OpenedStores stores,
      ModulePublicationReference reference, ProtectedReplayContext context) throws IOException {
    ProtectedOriginalParent opened = context.origins.get(reference);
    if (opened == null) {
      opened = openProtectedOriginalParent(configuration, stores, reference);
      context.origins.put(reference, opened);
    }
    return opened;
  }

  /** Reopens a real v8 parent with its own output registry and run-bound source-policy routes. */
  private static ProtectedOriginalParent openProtectedOriginalParent(
      Configuration configuration, OpenedStores stores, ModulePublicationReference reference)
      throws IOException {
    if (!(reference.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address))
      throw invalid();
    var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), address.runId());
    AnalysisRunRequest request = saved.request();
    if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || request.ontologyInputs().scopeSelection() == null) throw invalid();
    var output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), address.runId())
        .orElseThrow(OntologyConfiguredRuntime::invalid);
    OntologyRunOutput ontology = output.ontologyOutput();
    if (ontology == null || ontology.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !reference.equals(ontology.catalogCheckpoint())
        || !request.selectedSourceBasis().equals(ontology.sourceBasis())
        || !request.ontologyInputs().manifestFingerprint().equals(ontology.manifestFingerprint())
        || !request.ontologyInputs().evidenceInput().step05Reference().equals(ontology.evidencePublication())) throw invalid();
    FrozenConfiguration frozen = reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
    if ((frozen.kind() != FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT && frozen.kind() != FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION)
        || !sameNativeCanonical(object(frozen.document(), "sourceBasis"), sourceBasisNode(request.selectedSourceBasis()))) throw invalid();
    ModulePublicationReference base = moduleReference(object(object(frozen.document(), "upstreamRefs"), "baseCatalogCheckpoint"));
    if (!(base.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress baseAddress)) throw invalid();
    CanonicalModuleArtifactStore sourceModules = scopedPrerequisiteStore(configuration, stores,
        List.of(baseAddress.runId()), request.selectedSourceBasis());
    byte[] bytes = readBytes(canonicalFile(text(object(object(frozen.document(), "normalizedConfig"), "policies"), "output")));
    CanonicalArtifactPolicyRegistry registry = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(bytes), CANONICAL);
    if (!sameNativeCanonical(referenceNode(new ArtifactReference(registry.reference().artifactId(), registry.reference().sha256())),
        object(object(frozen.document(), "outputControls"), "artifactPolicyRegistryRef"))) throw invalid();
    CanonicalModuleArtifactStore parentModules = new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, registry, STORE_LIMITS);
    var reader = new OntologyArtifactReader(parentModules, stores.evidenceSteps(), sourceModules, refinementSourceReader(stores));
    var parent = reader.openScopedRefinementParent(reference, address.runId(), output);
    if (!request.selectedSourceBasis().equals(OntologyPublicationSupport.metadataValue(
            parent.input().sourceBasis(), SelectedSourceBasis.class))
        || !sameNativeCanonical(array(object(frozen.document(), "selectedScope"), "taskRefs"),
            parent.input().toJson().path("scope").path("taskRefs"))) throw invalid();
    return new ProtectedOriginalParent(parent, ontology, request, frozen, parentModules, sourceModules);
  }

  private static ProtectedCurrentParent openProtectedCurrent(Configuration configuration, OpenedStores stores,
      ModulePublicationReference reference, ProtectedOriginalParent origin, ProtectedReplayContext context) throws IOException {
    if (reference.equals(origin.parent().checkpoint()))
      return new ProtectedCurrentParent(reference, origin.parent().effectiveCatalog(), null,
          origin.output(), origin.request(), origin.parentModules());
    if (!context.visiting.add(reference)) throw invalid();
    try {
      if (!(reference.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)) throw invalid();
      var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), address.runId());
      AnalysisRunRequest request = saved.request();
      if (saved.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || request.ontologyInputs().scopeSelection() == null
          || !request.selectedSourceBasis().equals(origin.request().selectedSourceBasis())
          || !request.ontologyInputs().scopeSelection().equals(origin.request().ontologyInputs().scopeSelection())
          || !request.ontologyInputs().evidenceInput().equals(origin.request().ontologyInputs().evidenceInput())
          || !request.ontologyInputs().manifestFingerprint().equals(origin.request().ontologyInputs().manifestFingerprint())) throw invalid();
      OntologyRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), address.runId())
          .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
      if (output == null || !reference.equals(output.catalogCheckpoint())) throw invalid();
      FrozenConfiguration frozen = reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
      if (frozen.kind() != FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION) throw invalid();
      ObjectNode parentPlan = object(object(frozen.document(), "refinementExecution"), "plan").deepCopy();
      byte[] bytes = readBytes(canonicalFile(text(object(object(frozen.document(), "normalizedConfig"), "policies"), "output")));
      CanonicalArtifactPolicyRegistry registry = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(bytes), CANONICAL);
      if (!sameNativeCanonical(referenceNode(new ArtifactReference(registry.reference().artifactId(), registry.reference().sha256())),
          object(object(frozen.document(), "outputControls"), "artifactPolicyRegistryRef"))) throw invalid();
      CanonicalModuleArtifactStore modules = new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, registry, STORE_LIMITS);
      ConfiguredByTargetCorrectionVerifier verifier = new ConfiguredByTargetCorrectionVerifier(receipt -> {
        if (!address.runId().value().equals(receipt.path("patchRunId").asText())) throw invalid();
        try { return verifyProtectedByTarget(configuration, stores, parentPlan, receipt, context); }
        catch (IOException failure) { throw invalid(); }
      });
      var reader = new OntologyArtifactReader(modules, stores.evidenceSteps(), origin.sourceModules(), refinementSourceReader(stores), null, verifier);
      ObjectNode wrapper = reader.reopenProtectedByTarget(reference, output);
      JsonNode verifiedTarget = object(object(wrapper, "protectedByTargetCorrection"), "policy")
          .path("targets").path(0);
      if (!(verifiedTarget instanceof ObjectNode target)
          || !origin.parent().checkpoint().equals(moduleReference(
              object(object(target, "originalBuildReceipt"), "priorV8Checkpoint")))) throw invalid();
      OntologyRefinementInput.EffectiveCatalog effective = OntologyRefinementInput.EffectiveCatalog.reopen(object(wrapper, "effectiveCatalog"));
      ObjectNode derived = object(wrapper, "derivedView").deepCopy();
      return new ProtectedCurrentParent(reference, effective, derived, output, request, modules);
    } finally {
      context.visiting.remove(reference);
    }
  }

  /** Verifies a completed private PATCH without requiring its enclosing run output to exist yet. */
  private static ConfiguredByTargetCorrectionVerifier.Verified verifyProtectedByTarget(
      Configuration configuration, OpenedStores stores, ObjectNode plan, ObjectNode receipt) throws IOException {
    return verifyProtectedByTarget(configuration, stores, plan, receipt, new ProtectedReplayContext());
  }

  private static ConfiguredByTargetCorrectionVerifier.Verified verifyProtectedByTarget(
      Configuration configuration, OpenedStores stores, ObjectNode plan, ObjectNode receipt,
      ProtectedReplayContext replayContext) throws IOException {
    requireFields(receipt, Set.of("schemaVersion", "retainedParentCheckpoint", "policy", "patchRunId",
        "patchResult", "patchStartedSha256", "patchOutcomeSha256", "patchRawSha256"));
    if (!"ontology-protected-by-target-receipt-v1".equals(text(receipt, "schemaVersion"))
        || !PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(text(plan, "schemaVersion"))) throw invalid();
    ModulePublicationReference parentRef = moduleReference(object(plan, "baseCatalogCheckpoint"));
    if (!parentRef.equals(moduleReference(object(receipt, "retainedParentCheckpoint")))) throw invalid();
    ObjectNode policyWire = object(receipt, "policy");
    String policyHash = sha256(CANONICAL.encodeCanonical(policyWire).copyToByteArray());
    if (!policyHash.equals(text(object(plan, "protectedByTargetCorrection"), "sha256"))) throw invalid();
    OntologyRecordCorrectionPolicy policy = OntologyRecordCorrectionPolicy.reopenProtectedV4(policyWire);
    ModulePublicationReference originRef = policy.targets().get(0).originalBuildReceipt().priorV5Checkpoint();
    ProtectedOriginalParent opened = protectedOrigin(configuration, stores, originRef, replayContext);
    ProtectedCurrentParent current = openProtectedCurrent(configuration, stores, parentRef, opened, replayContext);
    if (!opened.parent().input().scope().taskRefs().equals(strictSortedStrings(array(object(plan, "scope"), "taskRefs")))
        || !opened.parent().input().scope().fingerprint().equals(text(object(plan, "scope"), "fingerprint"))) throw invalid();
    AnalysisRunId patchRun = AnalysisRunId.parse(text(receipt, "patchRunId"));
    var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), patchRun);
    AnalysisRunRequest request = saved.request();
    if (request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !request.selectedSourceBasis().equals(opened.request().selectedSourceBasis())
        || request.ontologyInputs().scopeSelection() == null
        || !request.ontologyInputs().scopeSelection().equals(opened.request().ontologyInputs().scopeSelection())
        || !request.ontologyInputs().evidenceInput().equals(opened.request().ontologyInputs().evidenceInput())
        || !request.ontologyInputs().manifestFingerprint().equals(opened.request().ontologyInputs().manifestFingerprint())) throw invalid();
    FrozenConfiguration frozen = reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
    if (frozen.kind() != FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION
        || !sameNativeCanonical(object(object(frozen.document(), "refinementExecution"), "plan"), plan)
        || !policyHash.equals(text(object(object(frozen.document(), "refinementExecution"), "resourceDigests"), "recordCorrectionPolicySha256"))) throw invalid();
    var originRun = ((org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) originRef.address()).runId();
    var originStore = new PrivateModelJobResultStore(configuration.journalDirectory(), originRun, "ontology-refinement");
    var original = org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.verifyByTargetOriginal(opened.parent(), policy, originStore);
    var texts = reopenRefinementSourceTexts(stores, request.selectedSourceBasis());
    var patchStore = new PrivateModelJobResultStore(configuration.journalDirectory(), patchRun, "ontology-refinement");
    int round = policy.targets().get(0).historicalAttempts().size() + 1;
    if (round > 3 || round > policy.targets().get(0).recipes().size()) throw invalid();
    verifyProtectedHistory(configuration, stores, policy, opened, texts, false);
    var patch = new org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop(patchStore)
        .verifyV8EffectivePatch(patchRun, policy, original, policy.targets().get(0).recipes().get(round - 1), texts);
    if (!sameNativeCanonical(patch.result().toJson(), object(receipt, "patchResult"))
        || !patch.startedSha256().equals(text(receipt, "patchStartedSha256"))
        || !patch.outcomeSha256().equals(text(receipt, "patchOutcomeSha256"))
        || !patch.rawSha256().equals(text(receipt, "patchRawSha256"))) throw invalid();
    var effective = policy.targets().get(0).recordKey() == null
        ? org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.applyV8IsolatedPatch(opened.parent(), current.effective(), policy, original, patch)
        : org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.applyV8EffectivePatch(opened.parent(), current.effective(), policy, original, patch);
    ObjectNode derived = org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.projectProtectedPatchView(
        opened.parent(), effective, current.derived(), policy, original, patch);
    ObjectNode wrapper = JsonNodeFactory.instance.objectNode();
    wrapper.put("schemaVersion", "ontology-protected-by-target-catalog-v1");
    wrapper.set("effectiveCatalog", effective.toJson());
    wrapper.set("derivedView", derived);
    wrapper.set("protectedByTargetCorrection", receipt.deepCopy());
    var parentReceipt = current.modules().reopen(parentRef).receipt();
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    for (var descriptor : parentReceipt.payloadArtifacts()) addNativeUpstream(upstream, descriptor);
    var originReceipt = opened.parentModules().reopen(originRef).receipt();
    for (var descriptor : originReceipt.payloadArtifacts()) addNativeUpstream(upstream, descriptor);
    for (ArtifactReference ref : parentReceipt.upstreamArtifacts()) {
      ArtifactReference prior = upstream.putIfAbsent(ref.artifactId().value(), ref);
      if (prior != null && !prior.equals(ref)) throw invalid();
    }
    List<ArtifactReference> ordered = upstream.values().stream().sorted(
        java.util.Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value()).thenComparing(ref -> ref.sha256().value())).toList();
    replayContext.stableIdentities.add(policy.targets().get(0).stableIdentity());
    return new ConfiguredByTargetCorrectionVerifier.Verified(wrapper, ordered, current.output());
  }

  private static ConfiguredByTargetCorrectionVerifier.VerifiedHistory verifyProtectedHistory(
      Configuration configuration, OpenedStores stores, OntologyRecordCorrectionPolicy policy,
      ProtectedOriginalParent origin, VerifiedSourceTextSet texts,
      boolean beforeDispatch) throws IOException {
    var target = policy.targets().get(0);
    int count = target.historicalAttempts().size();
    if (count >= 3 || count >= target.recipes().size()) throw invalid();
    var originRun = ((org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) origin.parent().checkpoint().address()).runId();
    var ledgerStore = new PrivateModelJobResultStore(configuration.journalDirectory(), originRun, "ontology-refinement");
    ObjectNode snapshot = ledgerStore.ontologyRefinementRecordAttemptSnapshot(target.stableIdentity(), 3);
    int used = snapshot.path("usedAttempts").asInt(-1);
    JsonNode rounds = snapshot.path("occupiedRounds");
    if (!"ontology-refinement-record-attempt-snapshot-v1".equals(snapshot.path("schemaVersion").asText())
        || !target.stableIdentity().equals(snapshot.path("stableIdentity").asText())
        || !target.stableIdentity().equals(snapshot.path("planIdSha256").asText())
        || snapshot.path("maxAttempts").asInt(-1) != 3 || used < count || used > 3
        || (beforeDispatch && used != count) || !rounds.isArray() || rounds.size() != used) throw invalid();
    for (int i = 0; i < used; i++) if (!rounds.get(i).isInt() || rounds.get(i).intValue() != i + 1) throw invalid();
    for (int i = 0; i < count; i++) {
      var attempt = target.historicalAttempts().get(i);
      AnalysisRunId priorRun = AnalysisRunId.parse(attempt.priorRunId());
      var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), priorRun);
      AnalysisRunRequest request = saved.request();
      if (request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || !request.selectedSourceBasis().equals(origin.request().selectedSourceBasis())
          || request.ontologyInputs().scopeSelection() == null
          || !request.ontologyInputs().scopeSelection().equals(origin.request().ontologyInputs().scopeSelection())
          || !request.ontologyInputs().evidenceInput().equals(origin.request().ontologyInputs().evidenceInput())
          || !request.ontologyInputs().manifestFingerprint().equals(origin.request().ontologyInputs().manifestFingerprint())) throw invalid();
      FrozenConfiguration frozen = reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
      if (frozen.kind() != FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION) throw invalid();
      ObjectNode execution = object(frozen.document(), "refinementExecution");
      ObjectNode plan = object(execution, "plan");
      RefinementFileReference reference = RefinementFileReference.fromNullable(plan.get("protectedByTargetCorrection"), "protected policy");
      if (reference == null) throw invalid();
      byte[] bytes = readBytes(reference.path());
      if (!reference.sha256().equals(sha256(bytes))
          || !reference.sha256().equals(text(object(execution, "resourceDigests"), "recordCorrectionPolicySha256"))) throw invalid();
      JsonNode wire = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(wire instanceof ObjectNode priorWire)) throw invalid();
      var priorPolicy = OntologyRecordCorrectionPolicy.reopenProtectedV4(priorWire);
      var priorTarget = priorPolicy.targets().get(0);
      if (!target.stableIdentity().equals(priorTarget.stableIdentity())
          || !origin.parent().checkpoint().equals(priorTarget.originalBuildReceipt().priorV5Checkpoint())
          || priorTarget.historicalAttempts().size() != i || priorTarget.recipes().size() <= i
          || !sameNativeCanonical(priorWire.path("targets").path(0).path("recipes").path(i),
              policy.toJson().path("targets").path(0).path("recipes").path(i))
          || !sameNativeCanonical(priorWire.path("targets").path(0).path("originalBuildReceipt"),
              policy.toJson().path("targets").path(0).path("originalBuildReceipt"))) throw invalid();
      for (int j = 0; j < i; j++)
        if (!priorTarget.historicalAttempts().get(j).equals(target.historicalAttempts().get(j))) throw invalid();
      var original = OntologyRecordCorrectionLoop.verifyByTargetOriginal(origin.parent(), priorPolicy, ledgerStore);
      var priorStore = new PrivateModelJobResultStore(configuration.journalDirectory(), priorRun, "ontology-refinement");
      new OntologyRecordCorrectionLoop(priorStore).authenticateV8HistoricalExecution(
          priorRun, priorPolicy, original, priorTarget.recipes().get(i), attempt, texts);
    }
    return new ConfiguredByTargetCorrectionVerifier.VerifiedHistory(target.stableIdentity(),
        sha256(CANONICAL.encodeCanonical(policy.toJson()).copyToByteArray()), count);
  }

  private static Prepared prepareProtectedByTarget(
      Configuration configuration, OpenedStores stores, RefinementPlan plan) throws IOException {
    ObjectNode planWire = plan.document();
    RefinementFileReference policyRef = RefinementFileReference.fromNullable(
        planWire.get("protectedByTargetCorrection"), "protected by-target correction");
    if (policyRef == null || !planWire.path("nativeRelationAdoptions").isNull()) throw invalid();
    byte[] policyBytes = readBytes(policyRef.path());
    if (!policyRef.sha256().equals(sha256(policyBytes))) throw invalid();
    JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(policyBytes));
    if (!(parsed instanceof ObjectNode policyWire)) throw invalid();
    OntologyRecordCorrectionPolicy policy = OntologyRecordCorrectionPolicy.reopenProtectedV4(policyWire);
    ModulePublicationReference parentRef = plan.baseCatalogCheckpoint();
    ModulePublicationReference originRef = policy.targets().get(0).originalBuildReceipt().priorV5Checkpoint();
    ProtectedReplayContext replay = new ProtectedReplayContext();
    ProtectedOriginalParent opened = protectedOrigin(configuration, stores, originRef, replay);
    ProtectedCurrentParent current = openProtectedCurrent(configuration, stores, parentRef, opened, replay);
    var request = opened.request();
    SelectedSourceBasis basis = request.selectedSourceBasis();
    if (!prepareSource(configuration, stores).basis().equals(basis)
        || !opened.parent().input().scope().equals(plan.scope())) throw invalid();
    ModulePublicationReference base = moduleReference(object(object(opened.frozen().document(), "upstreamRefs"), "baseCatalogCheckpoint"));
    var baseAddress = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) base.address();
    var baseSaved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), baseAddress.runId());
    AnalysisRunRequest baseRequest = baseSaved.request();
    if (baseRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !basis.equals(baseRequest.selectedSourceBasis())
        || !request.ontologyInputs().scopeSelection().equals(baseRequest.ontologyInputs().scopeSelection())
        || !request.ontologyInputs().evidenceInput().equals(baseRequest.ontologyInputs().evidenceInput())
        || !request.ontologyInputs().manifestFingerprint().equals(baseRequest.ontologyInputs().manifestFingerprint())) throw invalid();
    FrozenConfiguration baseFrozen = reopenFrozen(configuration, baseRequest.ontologyInputs().modelExecutionConfigurationRef());
    var originalBase = new OntologyCheckpointReader(opened.sourceModules(), stores.evidenceSteps(), refinementSourceReader(stores))
        .reopenScopedCatalog(base, basis);
    var selection = originalBase.verifiedScopedSelection();
    if (selection == null || !selection.finalTaskRefs().equals(plan.scope().taskRefs())
        || !selection.scopeReceiptSha256().equals(baseRequest.ontologyInputs().scopeSelection().receiptSha256())) throw invalid();
    var budgetProof = scopedRefinementBudgetProof(configuration, baseFrozen.document(), basis, baseAddress.runId(), plan.budget());
    ObjectNode inputWire = opened.parent().input().toJson();
    ObjectNode budget = inputWire.putObject("budget");
    budget.put("planId", plan.budget().planId()).put("maxStarts", plan.budget().maxStarts())
        .put("maxConcurrency", plan.budget().maxConcurrency()).put("usedStarts", 0);
    OntologyRefinementInput input = OntologyRefinementInput.reopen(inputWire);
    verifyRefinementInput(input, plan, basis);
    OntologyRunInputs provisional = decodeInputs(configuration, Target.REFINEMENT, basis, null,
        placeholderModelReference(), selection.finalTaskRefs(), baseRequest.ontologyInputs().scopeSelection());
    if (!provisional.evidenceInput().equals(baseRequest.ontologyInputs().evidenceInput())
        || !provisional.profile().equals(baseRequest.ontologyInputs().profile())
        || !provisional.manifestFingerprint().equals(baseRequest.ontologyInputs().manifestFingerprint())
        || !provisional.selectedTaskRefs().equals(baseRequest.ontologyInputs().selectedTaskRefs())) throw invalid();
    var originRun = ((org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) originRef.address()).runId();
    var originStore = new PrivateModelJobResultStore(configuration.journalDirectory(), originRun, "ontology-refinement");
    var original = OntologyRecordCorrectionLoop.verifyByTargetOriginal(opened.parent(), policy, originStore);
    ObjectNode originalCatalog = opened.parent().effectiveCatalog().toJson();
    ObjectNode currentCatalog = current.effective().toJson();
    for (String field : List.of("sourceBasis", "scope", "baseCheckpoint"))
      if (!sameNativeCanonical(originalCatalog.path(field), currentCatalog.path(field))) throw invalid();
    var correctionTarget = policy.targets().get(0);
    if (correctionTarget.recordKey() != null) {
      int matches = 0;
      for (JsonNode row : currentCatalog.path("relations"))
        if (correctionTarget.recordKey().equals(row.path("key").asText())) {
          if (!sameNativeCanonical(row, original.original())) throw invalid();
          matches++;
        }
      if (matches != 1) throw invalid();
    } else {
      ObjectNode originReceipt = (ObjectNode) policy.toJson().path("targets").path(0).path("originalBuildReceipt");
      ObjectNode isolatedEvidence = opened.parent().isolatedReplayEvidence(originReceipt.path("taskKey").asText(),
          originReceipt.path("targetSlot").asText(), "relations", correctionTarget.recordPath());
      String address = isolatedEvidence.path("namespaceAddress").asText();
      int matches = 0;
      for (JsonNode row : currentCatalog.path("isolated")) if (sameNativeCanonical(row, isolatedEvidence.path("isolatedRow"))) matches++;
      if (matches != 1) throw invalid();
      for (JsonNode row : currentCatalog.path("relations")) if (address.equals(row.path("key").asText())) throw invalid();
    }
    var texts = reopenRefinementSourceTexts(stores, basis);
    var preflightLoop = new OntologyRecordCorrectionLoop(originStore);
    var history = verifyProtectedHistory(configuration, stores, policy, opened, texts, true);
    var preflight = preflightLoop.beginForV8ProtectedOriginal(input, policy, texts, original, history);
    if (preflight.preparedReads().size() != 1) throw invalid();
    ProviderExecutionIdentity provider = providerExecutionIdentity(configuration, true, true);
    ObjectNode task = policy.targets().get(0).recipes().get(history.nextRound() - 1).taskTemplate();
    verifyRefinementTaskScope(task, input.scope(), OntologyPublicationSupport.sourceKeyFor(basis));
    verifyScopedFastTaskModelConfiguration(task, provider.identity());
    FrozenConfiguration currentFrozen = reopenFrozen(configuration, current.request().ontologyInputs().modelExecutionConfigurationRef());
    byte[] parentPolicyBytes = readBytes(canonicalFile(text(object(object(currentFrozen.document(), "normalizedConfig"), "policies"), "output")));
    CanonicalArtifactPolicyRegistry registry = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(parentPolicyBytes), CANONICAL);
    ArtifactControls controls = refinementOutputControls(originalBase.controls(), stores);
    ObjectNode frozen = frozenRefinementDocument(configuration, provisional, basis, controls, plan, input,
        preflight.preparedReads(), null, snapshotBaseOutputPolicy(configuration, parentPolicyBytes, registry),
        provider.identity(), provider.realPath());
    frozen.put("schemaVersion", PROTECTED_TARGET_CORRECTION_SCHEMA);
    object(frozen, "upstreamRefs").putNull("firstRoundCheckpoint");
    frozen.putNull("useExecution"); frozen.putNull("orchestration");
    ObjectNode scoped = object(frozen, "refinementExecution").putObject("verifiedScope");
    scoped.put("receiptSha256", selection.scopeReceiptSha256());
    ArrayNode finalRefs = scoped.putArray("finalTaskRefs"); selection.finalTaskRefs().forEach(finalRefs::add);
    ArrayNode stageRefs = scoped.putArray("stageTaskRefs"); selection.stageTaskRefs().forEach(stageRefs::add);
    scoped.set("readingKind", scopedKindNode(selection.readingKind()));
    object(object(baseFrozen.document(), "orchestration"), "budget").fields()
        .forEachRemaining(entry -> scoped.set(entry.getKey(), entry.getValue().deepCopy()));
    validateFrozenProtectedTargetCorrection(frozen);
    ConfiguredByTargetCorrectionVerifier verifier = new ConfiguredByTargetCorrectionVerifier(receipt -> {
      try { return verifyProtectedByTarget(configuration, stores, planWire, receipt); }
      catch (IOException failure) { throw invalid(); }
    }, () -> {
      try { return verifyProtectedHistory(configuration, stores, policy, opened, texts, true); }
      catch (IOException failure) { throw invalid(); }
    });
    var binding = new OntologyRefinementExecutionContext.ProtectedByTarget(opened.parent(),
        object(planWire, "baseCatalogCheckpoint"), policy, original, texts, verifier);
    return new Prepared(provisional, basis, null, controls, frozen, null, null,
        OntologyRefinementExecutionContext.scopedProtectedByTarget(input, opened.sourceModules(), budgetProof, binding));
  }

  private static Prepared prepareLegacyEntityCatalogReadings(
      Configuration configuration,
      OpenedStores stores,
      Target target,
      ModulePublicationReference firstRoundCheckpoint) {
    return prepareFoundation(configuration, stores, target, firstRoundCheckpoint, false);
  }

  /**
   * Private v9/v10 preparation reopens the already published v2 catalog rather than a current
   * source checkout. It therefore runs before {@link #prepareUseTaskReadings} and never reconstructs a global
   * ontology material set.
   */
  private static Prepared prepareScopedRefinement(
      Configuration configuration, OpenedStores stores, RefinementPlan plan) throws IOException {
    if ((!plan.isScopedBusinessView() && !plan.isReviewedScopedBusinessView() && !plan.isCanonicalRelationAdoption() && !plan.usesReferenceBindingContract())
        || plan.privateImport() != null
        || plan.historicalReplay() != null
        || plan.reviewedSupplement() != null
        || (plan.recordCorrectionPolicy() != null && !plan.tasks().isEmpty())
        || !(plan.baseCatalogCheckpoint().address()
            instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalid();

    PersistedAnalysisRunRequest persisted =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), address.runId());
    if (persisted.analysisRun().lifecycleState()
        != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED) throw invalid();
    AnalysisRunRequest baseRequest = persisted.request();
    if (baseRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS)
      throw invalid();
    if (!prepareSource(configuration, stores).basis().equals(baseRequest.selectedSourceBasis())) {
      throw invalid();
    }
    OntologyRunInputs baseInputs = baseRequest.ontologyInputs();
    if (baseInputs.operation() != OntologyRunInputs.Operation.CATALOG
        || baseInputs.firstRoundCheckpoint() != null
        || baseInputs.scopeSelection() == null
        || (baseInputs.scopeSelection().readingKind() == OntologyUseKind.COMPUTATION
            && !baseInputs.scopeSelection().prerequisiteRuns().isEmpty())) throw invalid();
    AnalysisRunOutput baseOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), address.runId())
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (baseOutput.ontologyOutput() == null
        || baseOutput.ontologyOutput().kind()
            != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !plan.baseCatalogCheckpoint().equals(baseOutput.ontologyOutput().catalogCheckpoint())
        || !baseRequest.selectedSourceBasis().equals(baseOutput.ontologyOutput().sourceBasis())
        || !baseInputs
            .manifestFingerprint()
            .equals(baseOutput.ontologyOutput().manifestFingerprint())) {
      throw invalid();
    }
    FrozenConfiguration baseFrozen =
        reopenFrozen(configuration, baseInputs.modelExecutionConfigurationRef());
    if ((!isStandardScopedVersion(baseFrozen.kind()) && !(plan.isCanonicalRelationAdoption() && isAffectedVersion(baseFrozen.kind())))
        || !baseFrozen.document().get("refinementExecution").isNull()
        || !object(baseFrozen.document(), "sourceBasis")
            .equals(sourceBasisNode(baseRequest.selectedSourceBasis()))
        || !sameFrozenProfile(object(baseFrozen.document(), "profile"), baseInputs.profile())
        || !array(object(baseFrozen.document(), "selectedScope"), "taskRefs")
            .equals(
                ONTOLOGY_CODEC
                    .requestJson(baseRequest)
                    .path("ontologyInputs")
                    .path("selectedTaskRefs"))
        || !text(
                object(object(baseFrozen.document(), "orchestration"), "identity"),
                "scopeReceiptSha256")
            .equals(baseInputs.scopeSelection().receiptSha256())
        || !scopedKindNode(baseInputs.scopeSelection().readingKind())
            .equals(object(baseFrozen.document(), "orchestration").get("readingKind"))
        || !OntologyRuntimeCodec.prerequisiteRunsToJson(
                baseInputs.scopeSelection().prerequisiteRuns())
            .equals(array(object(baseFrozen.document(), "orchestration"), "prerequisiteRuns"))
        || !text(object(baseFrozen.document(), "manifest"), "fingerprint")
            .equals(baseInputs.manifestFingerprint())
        || !sameCanonical(
            object(baseFrozen.document(), "profile"),
            object(configuration.ontology(), "profile"))) {
      throw invalid();
    }
    ObjectNode basePolicies = object(object(baseFrozen.document(), "normalizedConfig"), "policies");
    byte[] policyBytes = readBytes(canonicalFile(text(basePolicies, "output")));
    CanonicalArtifactPolicyRegistry registry;
    try {
      registry =
          CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(policyBytes), CANONICAL);
    } catch (RuntimeException invalid) {
      throw invalid();
    }
    CanonicalModuleArtifactStore baseModules = plan.isCanonicalRelationAdoption()
        ? scopedPrerequisiteStore(configuration, stores, List.of(address.runId()), baseRequest.selectedSourceBasis())
        : new FileSystemCanonicalModuleArtifactStore(stores.store(), CANONICAL, registry, STORE_LIMITS);
    RefinementScopedBase verified;
    if (plan.isCanonicalRelationAdoption()) {
      var actual = new OntologyCheckpointReader(baseModules, stores.evidenceSteps(), refinementSourceReader(stores),
          scopedProjectionVerifier(stores.store(), configuration.journalDirectory()))
          .reopenScopedCatalog(plan.baseCatalogCheckpoint(), baseRequest.selectedSourceBasis());
      verified = new RefinementScopedBase(actual.checkpoint(), actual.sourceBasis(), actual.evidencePublication(),
          actual.controls(), actual.manifest(), actual.verifiedScopedSelection(), actual.publishedOutcomes(),
          actual.verifiedCheckpointReceipt().moduleVersion(),
          OntologyRefinementInput.readScopedCatalog(actual, plan.scope(), plan.budget()));
    } else verified = reopenRefinementScopedBase(
            configuration,
            baseModules,
            stores,
            plan.baseCatalogCheckpoint(),
            baseRequest.selectedSourceBasis(),
            baseInputs.scopeSelection(),
            plan.scope(),
            plan.budget());
    var selection = verified.verifiedScopedSelection();
    if (selection == null
        || !(plan.isCanonicalRelationAdoption() ? OntologyUsePublicationContract.isScopedProducer(verified.moduleVersion()) : OntologyUsePublicationContract.isCompleteScopedProducer(verified.moduleVersion()))
        || !registry.reference().equals(verified.controls().artifactPolicyRegistryRef())
        || !controlsNode(verified.controls())
            .equals(object(baseFrozen.document(), "outputControls"))
        || !selection.scopeReceiptSha256().equals(baseInputs.scopeSelection().receiptSha256())
        || !selection.finalTaskRefs().equals(plan.scope().taskRefs())
        || !baseInputs.selectedTaskRefs().equals(Set.copyOf(selection.finalTaskRefs()))
        || !verified.evidencePublication().equals(baseInputs.evidenceInput().step05Reference())
        || !verified
            .manifest()
            .canonicalSha256()
            .equals(text(object(baseFrozen.document(), "useExecution"), "useManifestSha256"))
        || !verified
            .evidencePublication()
            .equals(baseOutput.ontologyOutput().evidencePublication())) {
      throw invalid();
    }
    var budgetProof =
        scopedRefinementBudgetProof(
            configuration,
            baseFrozen.document(),
            baseRequest.selectedSourceBasis(),
            address.runId(),
            plan.budget());
    OntologyRefinementInput input = verified.input();
    if (input == null) throw invalid();
    if (plan.usesReferenceBindingContract()
        && !"ontology-refinement-scoped-base-v2".equals(
            input.toJson().path("baseCheckpoint").path("schemaVersion").asText())) throw invalid();
    verifyRefinementInput(input, plan, baseRequest.selectedSourceBasis());
    OntologyRunInputs provisional =
        decodeInputs(
            configuration,
            Target.REFINEMENT,
            baseRequest.selectedSourceBasis(),
            null,
            placeholderModelReference(),
            selection.finalTaskRefs(),
            baseInputs.scopeSelection());
    if (!provisional.evidenceInput().equals(baseInputs.evidenceInput())
        || !provisional
            .evidenceInput()
            .expectedSourceBasis()
            .equals(baseRequest.selectedSourceBasis())
        || !java.util.Objects.equals(
            provisional.navigationPublication(), baseInputs.navigationPublication())
        || !java.util.Objects.equals(
            provisional.persistencePublication(), baseInputs.persistencePublication())
        || !provisional.profile().equals(baseInputs.profile())
        || !provisional.manifestFingerprint().equals(baseInputs.manifestFingerprint())
        || !provisional.selectedTaskRefs().equals(baseInputs.selectedTaskRefs())) throw invalid();
    ArtifactControls controls = refinementOutputControls(verified.controls(), stores);
    ProviderExecutionIdentity provider = providerExecutionIdentity(configuration, true, plan.usesReferenceBindingContract());
    List<OntologyRefinementInput.Task> verifiedTasks =
        verifyScopedRefinementTasks(
            configuration,
            stores,
            baseModules,
            address.runId(),
            plan,
            input,
            baseRequest.selectedSourceBasis(),
            selection.stageTaskRefs(),
            provider.identity());
    List<OntologyRefinementInput.PreparedRead> verifiedReads =
        verifiedTasks.stream()
            .map(
                task ->
                    (plan.usesReferenceBindingContract()
                        ? OntologyRefinementMaterial.prepareScopedFastV2(
                            task.verifiedActualInput(), task.verifiedSourceMap(), task)
                        : OntologyRefinementMaterial.prepareActual(
                            task.verifiedActualInput(), task.verifiedSourceMap(), task)))
            .toList();
    OntologyRecordCorrectionPolicy correctionPolicy = null;
    VerifiedSourceTextSet correctionTexts = null;
    ScopedGeneratedOriginals protectedOriginals = null;
    if (plan.recordCorrectionPolicy() != null) {
      correctionPolicy =
          readRecordCorrectionPolicy(
              plan.recordCorrectionPolicy(), baseRequest.selectedSourceBasis(), true);
      correctionTexts = reopenRefinementSourceTexts(stores, baseRequest.selectedSourceBasis());
      protectedOriginals =
          authenticateScopedGeneratedOriginals(
              configuration,
              stores,
              plan,
              input,
              baseRequest,
              baseModules,
              selection.stageTaskRefs(),
              provider.identity(),
              correctionPolicy);
      List<OntologyRefinementInput.PreparedRead> combined = new ArrayList<>(verifiedReads);
      combined.addAll(
          preflightScopedGeneratedRecipes(
              correctionPolicy,
              input,
              baseRequest.selectedSourceBasis(),
              correctionTexts,
              provider.identity(),
              protectedOriginals.originals()));
      verifiedReads = List.copyOf(combined);
    }
    ObjectNode frozen =
        frozenRefinementDocument(
            configuration,
            provisional,
            baseRequest.selectedSourceBasis(),
            controls,
            plan,
            input,
            verifiedReads,
            null,
            snapshotBaseOutputPolicy(configuration, policyBytes, registry),
            provider.identity(),
            provider.realPath());
    frozen.put("schemaVersion", plan.isCanonicalRelationAdoption() ? NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA : plan.isProtectedScopedCorrection() ? PROTECTED_SCOPED_CORRECTION_SCHEMA : plan.isNativeRelationReplacement() ? NATIVE_RELATION_REPLACEMENT_SCHEMA : plan.isReviewedScopedBusinessView() ? REVIEWED_SCOPED_BUSINESS_VIEW_SCHEMA : SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA);
    object(frozen, "upstreamRefs").putNull("firstRoundCheckpoint");
    frozen.putNull("useExecution");
    frozen.putNull("orchestration");
    ObjectNode scoped = object(frozen, "refinementExecution").putObject("verifiedScope");
    scoped.put("receiptSha256", selection.scopeReceiptSha256());
    ArrayNode finalRefs = scoped.putArray("finalTaskRefs");
    selection.finalTaskRefs().forEach(finalRefs::add);
    ArrayNode stageRefs = scoped.putArray("stageTaskRefs");
    selection.stageTaskRefs().forEach(stageRefs::add);
    scoped.set("readingKind", scopedKindNode(selection.readingKind()));
    object(object(baseFrozen.document(), "orchestration"), "budget")
        .fields()
        .forEachRemaining(entry -> scoped.set(entry.getKey(), entry.getValue().deepCopy()));
    OntologyBusinessViewImport.VerifiedBusinessView businessView = null;
    if (plan.isCanonicalRelationAdoption()) {
      RefinementFileReference ref = RefinementFileReference.fromNullable(plan.document().get("nativeRelationAdoption"), "native relation adoption");
      JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(readBytes(ref.path())));
      if (!(parsed instanceof ObjectNode adoption) || !ref.sha256().equals(sha256(CANONICAL.encodeCanonical(adoption).copyToByteArray()))) throw invalid();
      verifyNativeAdoption(configuration, stores, plan.document(), adoption);
      validateFrozenNativeReferenceRecord(frozen);
      ConfiguredNativeAdoptionVerifier verifier = new ConfiguredNativeAdoptionVerifier(candidate -> {
        if (!ref.sha256().equals(sha256(CANONICAL.encodeCanonical(candidate).copyToByteArray()))) throw invalid();
        try { return verifyNativeAdoption(configuration, stores, plan.document(), candidate); }
        catch (IOException failure) { throw invalid(); }
      });
      return new Prepared(provisional, baseRequest.selectedSourceBasis(), null, controls, frozen, null, null,
          OntologyRefinementExecutionContext.scopedNativeAdoption(input, baseModules, budgetProof, adoption, verifier));
    } else if (plan.isReviewedScopedBusinessView()) {
      frozen
          .with("refinementExecution")
          .put("businessViewRecipeSha256", plan.businessViewRecipe().sha256());
      businessView =
          OntologyBusinessViewImport.open(
              plan.businessViewRecipe().path(),
              plan.businessViewRecipe().sha256(),
              new OntologyCheckpointReader(baseModules, stores.evidenceSteps(), null,
                  scopedProjectionVerifier(stores.store(), configuration.journalDirectory())),
              plan.baseCatalogCheckpoint(),
              refinementSourceReader(stores),
              baseRequest.selectedSourceBasis(),
              input.scope(),
              input.budget(),
              new PrivateModelJobResultStore(
                  configuration.journalDirectory(), address.runId(), "ontology-refinement"),
              selection.readingKind());
      validateFrozenReviewedScopedBusinessView(frozen);
    } else if (plan.isProtectedScopedCorrection()) {
      validateFrozenProtectedScopedCorrection(frozen);
    } else if (plan.isNativeRelationReplacement()) {
      validateFrozenNativeRelationReplacement(frozen);
    } else {
      validateFrozenScopedUseOrBusinessView(frozen);
    }
    return new Prepared(
        provisional,
        baseRequest.selectedSourceBasis(),
        null,
        controls,
        frozen,
        null,
        null,
        businessView != null
            ? OntologyRefinementExecutionContext.scopedBusinessView(
                input, baseModules, budgetProof, businessView)
            : plan.usesReferenceBindingContract()
                ? OntologyRefinementExecutionContext.scopedFastV2(
                    input, verifiedTasks, baseModules, refinementExactReuses(plan, verifiedTasks), budgetProof)
                : correctionPolicy == null
                ? OntologyRefinementExecutionContext.scopedNormal(
                    input,
                    verifiedTasks,
                    baseModules,
                    refinementExactReuses(plan, verifiedTasks),
                    budgetProof)
                : OntologyRefinementExecutionContext.scopedProtected(
                    input,
                    verifiedTasks,
                    baseModules,
                    budgetProof,
                    correctionPolicy,
                    correctionTexts,
                    java.util.Objects.requireNonNull(protectedOriginals, "protected originals")
                        .binding()));
  }

  /**
   * Authenticates the saved first-layer budget against its original, already initialized journal.
   */
  private static OntologyUseExecutionContext.ScopedReadingBudgetProof scopedRefinementBudgetProof(
      Configuration configuration,
      ObjectNode baseFrozen,
      SelectedSourceBasis basis,
      AnalysisRunId baseRunId,
      OntologyRefinementInput.Budget planBudget)
      throws IOException {
    ObjectNode orchestration = object(baseFrozen, "orchestration");
    ObjectNode budget = object(orchestration, "budget");
    return scopedRefinementBudgetProof(configuration, budget,
        strictSortedStrings(array(object(object(orchestration, "scope"), "receipt"), "entryIds")),
        text(object(object(baseFrozen, "normalizedConfig"), "paths"), "journalDirectory"),
        basis, baseRunId, planBudget);
  }

  private static OntologyUseExecutionContext.ScopedReadingBudgetProof scopedRefinementBudgetProof(
      Configuration configuration, ObjectNode budget, List<String> originalEntryIds,
      String originalJournalDirectory, SelectedSourceBasis basis, AnalysisRunId baseRunId,
      OntologyRefinementInput.Budget planBudget) throws IOException {
    String basisSha =
        sha256(
            CANONICAL
                .encodeCanonical(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis))
                .copyToByteArray());
    List<String> entries = strictSortedStrings(array(budget, "completeGeneratedEntryIds"));
    int starts = positiveInt(budget, "maxStarts");
    int concurrency = positiveInt(budget, "maxConcurrency");
    int ceiling = positiveInt(budget, "cohortMaxConcurrency");
    Path journal = configuration.journalDirectory().toRealPath();
    Path originalJournal = Path.of(originalJournalDirectory).toRealPath();
    if (!journal.equals(originalJournal)
        || !basisSha.equals(text(budget, "sourceBasisSha256"))
        || !entries.equals(originalEntryIds)
        || concurrency != configuration.maxConcurrentJobs()
        || !text(budget, "quotaScope").equals(configuration.provider().quotaScope())
        || planBudget.maxStarts() > starts
        || planBudget.maxConcurrency() > ceiling) throw invalid();
    String cohortId = text(budget, "cohortId");
    requireHash(cohortId);
    Path root = journal.resolve("ontology-reading-budgets-v2");
    Path cohort = root.resolve(cohortId);
    if (Files.isSymbolicLink(root)
        || Files.isSymbolicLink(cohort)
        || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)
        || !Files.isDirectory(cohort, LinkOption.NOFOLLOW_LINKS)
        || !root.equals(root.toRealPath())
        || !cohort.equals(cohort.toRealPath())) throw invalid();
    for (String file : List.of("reservation.lock", "initialization.json", "limits.json")) {
      if (Files.isSymbolicLink(cohort.resolve(file))
          || !Files.isRegularFile(cohort.resolve(file), LinkOption.NOFOLLOW_LINKS)) throw invalid();
    }
    for (String directory : List.of("starts", "observed", "finished")) {
      if (Files.isSymbolicLink(cohort.resolve(directory))
          || !Files.isDirectory(cohort.resolve(directory), LinkOption.NOFOLLOW_LINKS))
        throw invalid();
    }
    var store = new PrivateModelJobResultStore(journal, baseRunId, "ontology-refinement");
    var actual = store.bindOntologyReadingBudget(basisSha, entries, starts, ceiling);
    if (!actual.cohortId().equals(cohortId)
        || !actual.sourceBasisSha256().equals(basisSha)
        || !actual.entryIds().equals(entries)
        || actual.maxStarts() != starts
        || actual.maxConcurrency() != ceiling) throw invalid();
    store.ontologyReadingBudget(actual);
    return new OntologyUseExecutionContext.ScopedReadingBudgetProof(
        journal,
        cohortId,
        basisSha,
        entries,
        starts,
        concurrency,
        ceiling,
        configuration.provider().quotaScope());
  }

  /** Reissues each selected menu and builds only its independently reopened physical slices. */
  private static List<OntologyRefinementInput.Task> verifyScopedRefinementTasks(
      Configuration configuration,
      OpenedStores stores,
      CanonicalModuleArtifactStore publicationModules,
      AnalysisRunId baseRunId,
      RefinementPlan plan,
      OntologyRefinementInput input,
      SelectedSourceBasis basis,
      List<String> stageRefs,
      ObjectNode binding)
      throws IOException {
    if (plan.tasks().isEmpty()) return List.of();
    VerifiedSourceTextSet texts = reopenRefinementSourceTexts(stores, basis);
    Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents =
        new LinkedHashMap<>();
    for (var document : texts.documents()) {
      if (documents.putIfAbsent(document.path(), document) != null) throw invalid();
    }
    List<OntologyRefinementInput.Task> result = new ArrayList<>();
    Map<String, ObjectNode> issuedMenus = new LinkedHashMap<>();
    for (RefinementTaskPlan planned : plan.tasks()) {
      ObjectNode task = planned.task();
      if (!"BUILD".equals(text(task, "kind"))
          || input.scope().taskRefs().contains(text(task, "taskKey"))) throw invalid();
      verifyRefinementTaskScope(
          task, input.scope(), OntologyPublicationSupport.sourceKeyFor(basis));
      if (plan.usesReferenceBindingContract()) verifyScopedFastTaskModelConfiguration(task, binding);
      else verifyScopedNormalTaskModelConfiguration(task, binding);
      verifyRefinementTaskCandidates(input, null, null, task);
      ObjectNode actual = JsonNodeFactory.instance.objectNode();
      ArrayNode bodies = actual.putArray("bodyStore");
      ArrayNode units = actual.putArray("sourceUnits");
      ObjectNode sourceMap = JsonNodeFactory.instance.objectNode();
      sourceMap.put("sourceKey", OntologyPublicationSupport.sourceKeyFor(basis));
      ArrayNode locators = sourceMap.putArray("sourceLocators");
      ArrayNode originals = sourceMap.putArray("originalBodies");
      ArrayNode origins = sourceMap.putArray("bodyOrigins");
      ArrayNode readings = sourceMap.putArray("readingBlocks");
      Set<String> selectedRefs = new LinkedHashSet<>();
      String issuedSourceTask = null;
      for (JsonNode value : array(task, "sourceMenu")) {
        if (!(value instanceof ObjectNode selected)) throw invalid();
        requireFields(
            selected, Set.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef"));
        String sourceTask = text(selected, "sourceTaskRef");
        String sourceRef = text(selected, "sourceRef");
        if (!stageRefs.contains(sourceTask)
            || !selectedRefs.add(sourceRef)
            || (issuedSourceTask != null && !issuedSourceTask.equals(sourceTask))) throw invalid();
        issuedSourceTask = sourceTask;
        ObjectNode menu = issuedMenus.get(sourceTask);
        if (menu == null) {
          JsonNode parsed =
              CANONICAL.parseCanonical(
                  ImmutableBytes.copyOf(
                      sourceMenu(
                          configuration, stores, baseRunId, sourceTask, publicationModules)));
          if (!(parsed instanceof ObjectNode issuedMenu)
              || !planned
                  .sourceMenuReceiptSha256()
                  .equals(text(issuedMenu, "sourceMenuReceiptSha256"))) throw invalid();
          issuedMenus.put(sourceTask, issuedMenu);
          menu = issuedMenu;
        }
        if (!planned.sourceMenuReceiptSha256().equals(text(menu, "sourceMenuReceiptSha256"))) {
          throw invalid();
        }
        for (JsonNode gap : array(menu, "gaps")) {
          if (sourceRef.equals(gap.path("sourceRef").asText()))
            throw new IllegalStateException("REFINEMENT_SELECTED_SOURCE_GAP");
        }
        ObjectNode issued = null;
        for (JsonNode item : array(menu, "items")) {
          boolean matches = true;
          for (String key :
              List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef")) {
            if (!selected.path(key).equals(item.path(key))) matches = false;
          }
          if (matches) {
            if (issued != null || !(item instanceof ObjectNode)) throw invalid();
            issued = (ObjectNode) item;
          }
        }
        if (issued == null || !"LOCATOR_SLICE".equals(text(issued, "mode")))
          throw new IllegalStateException("REFINEMENT_SELECTED_SOURCE_GAP");
        ObjectNode physical = object(issued, "physical");
        String path = text(physical, "path");
        String hash = text(physical, "sha256");
        var document = documents.get(path);
        if (document == null || !hash.equals(document.sha256().value()))
          throw new IllegalStateException("REFINEMENT_SELECTED_SOURCE_GAP");
        String full;
        try {
          full =
              StandardCharsets.UTF_8
                  .newDecoder()
                  .decode(java.nio.ByteBuffer.wrap(document.rawUtf8().copyToByteArray()))
                  .toString();
        } catch (java.nio.charset.CharacterCodingException malformed) {
          throw new IllegalStateException("REFINEMENT_SELECTED_SOURCE_GAP", malformed);
        }
        ObjectNode range = object(physical, "range");
        JsonNode startNode = range.path("startOffsetUtf16");
        JsonNode lengthNode = range.path("lengthUtf16");
        if (!startNode.isIntegralNumber()
            || !startNode.canConvertToInt()
            || !lengthNode.isIntegralNumber()
            || !lengthNode.canConvertToInt()) throw invalid();
        int start = startNode.intValue(), length = lengthNode.intValue();
        long endLong = (long) start + length;
        if (start < 0 || length <= 0 || endLong > full.length())
          throw new IllegalStateException("REFINEMENT_SELECTED_SOURCE_GAP");
        int end = (int) endLong;
        if ((start > 0
                && Character.isLowSurrogate(full.charAt(start))
                && Character.isHighSurrogate(full.charAt(start - 1)))
            || (end < full.length()
                && Character.isLowSurrogate(full.charAt(end))
                && Character.isHighSurrogate(full.charAt(end - 1))))
          throw new IllegalStateException("REFINEMENT_SELECTED_SOURCE_GAP");
        String slice = full.substring(start, end);
        if (!sha256(slice.getBytes(StandardCharsets.UTF_8)).equals(text(issued, "bodySha256")))
          throw invalid();
        String blockRef = text(selected, "blockRef");
        String bodyRef = "body-" + blockRef;
        String originalRef = "original-" + blockRef;
        bodies
            .addObject()
            .put("bodyRef", bodyRef)
            .put("originalBodyRef", originalRef)
            .put("language", "source")
            .put("text", slice);
        ObjectNode unit = units.addObject().put("unitRef", sourceRef).put("role", "SOURCE");
        unit.putArray("useRefs").add(sourceTask);
        unit.putArray("selectionRefs").add(text(selected, "shortKey"));
        unit.putArray("blocks").addObject().put("blockRef", blockRef).put("bodyRef", bodyRef);
        ObjectNode locator =
            locators.addObject().put("unitRef", sourceRef).put("path", path).put("sha256", hash);
        locator.putObject("range").put("startOffsetUtf16", start).put("lengthUtf16", length);
        originals
            .addObject()
            .put("bodyRef", originalRef)
            .put("language", "source")
            .put("text", full);
        ObjectNode origin = origins.addObject().put("bodyRef", originalRef);
        origin.putObject("range").put("path", path).put("sha256", hash).put("startOffsetUtf16", 0);
        ObjectNode reading =
            readings
                .addObject()
                .put("sourceRef", sourceRef)
                .put("blockRef", blockRef)
                .put("bodyRef", bodyRef)
                .put("originalBodyRef", originalRef);
        reading
            .putObject("sourceRange")
            .put("bodyRef", originalRef)
            .put("path", path)
            .put("sha256", hash)
            .put("projectedStartOffsetUtf16", start)
            .put("sourceStartOffsetUtf16", start)
            .put("lengthUtf16", length);
      }
      if (plan.usesReferenceBindingContract()) {
        ObjectNode slots = planned.targetSlots();
        verifyScopedTargetSlots(input, task, slots);
        actual.set("targetSlots", slots.deepCopy());
        sourceMap.put("sourceMenuReceiptSha256", planned.sourceMenuReceiptSha256());
        if (plan.isProtectedScopedCorrection()) sourceMap.put("schemaEncoding", OntologyRefinementMaterial.SHARED_ENUM_SCHEMA_ENCODING);
      }
      if (plan.usesReferenceBindingContract())
        OntologyRefinementMaterial.verifyScopedFastFrozenSourceRecipe(actual, sourceMap, task, texts);
      else OntologyRefinementMaterial.verifyFrozenSourceRecipe(actual, sourceMap, task, texts);
      result.add(new OntologyRefinementInput.Task(task, actual, sourceMap));
    }
    return List.copyOf(result);
  }

  private static void verifyScopedFastTaskModelConfiguration(ObjectNode task, ObjectNode binding) {
    ObjectNode config = object(task, "modelConfiguration");
    requireFields(config, Set.of("model", "reasoningEffort", "serviceTier", "fastMode"));
    ObjectNode runtime = object(binding, "runtimeIdentity");
    if (!"fast".equals(text(binding, "serviceTier"))
        || !"fast".equals(text(config, "serviceTier"))
        || !config.path("fastMode").isBoolean()
        || !config.path("fastMode").booleanValue()
        || !text(config, "model").equals(text(runtime, "model"))
        || !text(config, "reasoningEffort").equals(text(runtime, "reasoningEffort"))) throw invalid();
  }

  private static void verifyScopedTargetSlots(
      OntologyRefinementInput input, ObjectNode task, ObjectNode slots) {
    if (slots == null || slots.isEmpty()) throw invalid();
    for (var fields = slots.fields(); fields.hasNext(); ) {
      var entry = fields.next();
      if (entry.getKey().isBlank() || !(entry.getValue() instanceof ObjectNode slot)) throw invalid();
      requireFields(slot, Set.of("targetRef", "facet", "requestedKinds", "sourceRoles"));
      ObjectNode target = object(slot, "targetRef");
      boolean matched = false;
      for (JsonNode candidate : array(task, "candidateMenu")) {
        JsonNode facets = candidate.path("sourceFacets");
        if (facets.isArray() && facets.size() == 1 && target.equals(facets.get(0))
            && slot.path("facet").equals(candidate.path("record"))) {
          if (matched) throw invalid();
          matched = true;
        }
      }
      if (!matched || !input.scope().taskRefs().contains(text(target, "taskRef"))) throw invalid();
    }
  }

  private static void verifyScopedNormalTaskModelConfiguration(
      ObjectNode task, ObjectNode binding) {
    ObjectNode config = object(task, "modelConfiguration");
    requireFields(config, Set.of("model", "reasoningEffort", "serviceTier", "fastMode"));
    ObjectNode runtime = object(binding, "runtimeIdentity");
    if (!"default".equals(text(binding, "serviceTier"))
        || !"default".equals(text(config, "serviceTier"))
        || !config.path("fastMode").isBoolean()
        || config.path("fastMode").booleanValue()
        || !text(config, "model").equals(text(runtime, "model"))
        || !text(config, "reasoningEffort").equals(text(runtime, "reasoningEffort")))
      throw invalid();
  }

  private static Prepared prepareRefinement(
      Configuration configuration,
      OpenedStores stores,
      ModulePublicationReference firstRoundCheckpoint,
      RefinementPlan plan)
      throws IOException {
    RefinementBase base = reopenRefinementBase(configuration, stores, firstRoundCheckpoint, plan);
    OntologyRunInputs provisional =
        decodeInputs(
            configuration,
            Target.REFINEMENT,
            base.sourceBasis(),
            firstRoundCheckpoint,
            placeholderModelReference());
    verifyRefinementPublicInputs(
        provisional, base.baseInputs(), firstRoundCheckpoint, base.sourceBasis());

    OntologyRefinementInput input = base.opened().input();
    if (plan.privateImport() != null) {
      input =
          OntologyRefinementImport.load(
              input, plan.privateImport().path(), plan.privateImport().sha256());
    }
    verifyRefinementInput(input, plan, base.sourceBasis());
    ObjectNode reviewedSupplementPackage =
        plan.reviewedSupplement() == null
            ? null
            : readReviewedSupplementPackage(plan.reviewedSupplement());
    VerifiedSourceTextSet sourceTexts =
        plan.requiresFrozenSourceTexts()
            ? reopenRefinementSourceTexts(stores, base.sourceBasis())
            : null;
    OntologyRecordCorrectionPolicy correctionPolicy =
        plan.recordCorrectionPolicy() == null
            ? null
            : readRecordCorrectionPolicy(plan.recordCorrectionPolicy(), base.sourceBasis());
    OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog =
        reviewedSupplementPackage == null
            ? null
            : reopenReviewedSupplementBaseline(
                input, reviewedSupplementPackage, stores, base.refinementBaseModules());
    if (historicalEffectiveCatalog == null && plan.historicalReplay() != null) {
      historicalEffectiveCatalog =
          OntologyRefinementHistory.load(
              input, plan.historicalReplay().path(), plan.historicalReplay().sha256(), sourceTexts);
    }
    OntologyReviewedSupplement reviewedSupplement =
        reviewedSupplementPackage == null
            ? null
            : verifiedReviewedSupplement(
                reviewedSupplementPackage,
                historicalEffectiveCatalog,
                sourceTexts,
                configuration.journalDirectory(),
                correctionPolicy);
    ArtifactControls controls = refinementOutputControls(base.baseControls(), stores);
    ObjectNode executionBinding = providerExecutionIdentity(configuration, true).identity();
    List<OntologyRefinementInput.Task> verifiedTasks =
        verifyRefinementTasks(
            input,
            plan,
            historicalEffectiveCatalog,
            reviewedSupplement,
            base.sourceBasis(),
            sourceTexts,
            executionBinding);
    List<OntologyRefinementInput.PreparedRead> verifiedReads =
        verifiedTasks.stream()
            .map(
                task ->
                    OntologyRefinementMaterial.prepareActual(
                        task.verifiedActualInput(), task.verifiedSourceMap(), task))
            .toList();
    List<OntologyRefinementInput.PreparedRead> correctionRecipeReads =
        preflightRecordCorrectionRecipes(
            correctionPolicy,
            input,
            historicalEffectiveCatalog,
            reviewedSupplement,
            base.sourceBasis(),
            sourceTexts,
            executionBinding);
    List<OntologyRefinementInput.PreparedRead> frozenMaterialReads = new ArrayList<>(verifiedReads);
    frozenMaterialReads.addAll(correctionRecipeReads);
    Map<String, OntologyRefinementExecutionContext.ExactReuse> exactReuses =
        refinementExactReuses(plan, verifiedTasks);
    OntologyRefinementExecutionContext context =
        new OntologyRefinementExecutionContext(
            input,
            verifiedTasks,
            historicalEffectiveCatalog,
            base.refinementBaseModules(),
            exactReuses,
            reviewedSupplement,
            correctionPolicy,
            correctionPolicy == null ? null : sourceTexts,
            base.opened().binding());
    ObjectNode frozen =
        frozenRefinementDocument(
            configuration,
            provisional,
            base.sourceBasis(),
            controls,
            plan,
            input,
            frozenMaterialReads,
            reviewedSupplement,
            base.baseOutputPolicy(),
            executionBinding,
            providerExecutionIdentity(configuration, true).realPath());
    return new Prepared(
        provisional, base.sourceBasis(), null, controls, frozen, null, null, context);
  }

  /** Reads the one SHA-bound private review package before inspecting its optional V3 baseline. */
  private static ObjectNode readReviewedSupplementPackage(RefinementFileReference reference)
      throws IOException {
    byte[] bytes = readBytes(reference.path());
    if (!reference.sha256().equals(sha256(bytes))) {
      throw invalid();
    }
    try {
      JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(parsed instanceof ObjectNode packageWire)) {
        throw invalid();
      }
      return packageWire;
    } catch (RuntimeException malformed) {
      throw invalid();
    }
  }

  /** Reads one SHA-bound finite correction policy; it never expands a directory or source path. */
  private static OntologyRecordCorrectionPolicy readRecordCorrectionPolicy(
      RefinementFileReference reference, SelectedSourceBasis basis) throws IOException {
    return readRecordCorrectionPolicy(reference, basis, false);
  }

  private static OntologyRecordCorrectionPolicy readRecordCorrectionPolicy(
      RefinementFileReference reference, SelectedSourceBasis basis, boolean protectedV3)
      throws IOException {
    byte[] bytes = readBytes(reference.path());
    if (!reference.sha256().equals(sha256(bytes))) throw invalid();
    try {
      JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(parsed instanceof ObjectNode wire)) throw invalid();
      OntologyRecordCorrectionPolicy policy =
          protectedV3
              ? OntologyRecordCorrectionPolicy.reopenProtectedV3(wire)
              : OntologyRecordCorrectionPolicy.reopen(wire);
      if (!OntologyPublicationSupport.sourceKeyFor(basis).equals(policy.sourceBasisKey())) {
        throw invalid();
      }
      return policy;
    } catch (IllegalArgumentException malformed) {
      throw invalid();
    }
  }

  /** Authenticates one saved BUILD and its v5 projection before accepting any protected recipe. */
  private static ScopedGeneratedOriginals authenticateScopedGeneratedOriginals(
      Configuration configuration,
      OpenedStores stores,
      RefinementPlan plan,
      OntologyRefinementInput input,
      AnalysisRunRequest baseRequest,
      CanonicalModuleArtifactStore baseModules,
      List<String> stageRefs,
      ObjectNode binding,
      OntologyRecordCorrectionPolicy policy)
      throws IOException {
    var first = policy.targets().get(0).originalBuildReceipt();
    if (first == null) throw invalid();
    for (var target : policy.targets()) {
      if (!first.equals(target.originalBuildReceipt()) || target.recordKey() == null)
        throw invalid();
    }
    AnalysisRunId priorId = AnalysisRunId.parse(first.priorRunId());
    PersistedAnalysisRunRequest persisted =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), priorId);
    if (persisted.analysisRun().lifecycleState()
            != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
        || persisted.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !baseRequest.selectedSourceBasis().equals(persisted.request().selectedSourceBasis())) {
      throw invalid();
    }
    OntologyRunInputs priorInputs = persisted.request().ontologyInputs();
    OntologyRunInputs baseInputs = baseRequest.ontologyInputs();
    if (priorInputs.operation() != OntologyRunInputs.Operation.CATALOG
        || priorInputs.firstRoundCheckpoint() != null
        || !java.util.Objects.equals(priorInputs.scopeSelection(), baseInputs.scopeSelection())
        || !priorInputs.selectedTaskRefs().equals(baseInputs.selectedTaskRefs())
        || !priorInputs.evidenceInput().equals(baseInputs.evidenceInput())
        || !java.util.Objects.equals(
            priorInputs.navigationPublication(), baseInputs.navigationPublication())
        || !java.util.Objects.equals(
            priorInputs.persistencePublication(), baseInputs.persistencePublication())
        || !priorInputs.profile().equals(baseInputs.profile())
        || !priorInputs.manifestFingerprint().equals(baseInputs.manifestFingerprint()))
      throw invalid();
    AnalysisRunOutput output =
        RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), priorId)
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (output.ontologyOutput() == null
        || output.ontologyOutput().kind()
            != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !first.priorV5Checkpoint().equals(output.ontologyOutput().catalogCheckpoint())
        || !baseRequest.selectedSourceBasis().equals(output.ontologyOutput().sourceBasis())
        || !priorInputs.manifestFingerprint().equals(output.ontologyOutput().manifestFingerprint())
        || !priorInputs
            .evidenceInput()
            .step05Reference()
            .equals(output.ontologyOutput().evidencePublication())) {
      throw invalid();
    }
    FrozenConfiguration priorFrozen =
        reopenFrozen(configuration, priorInputs.modelExecutionConfigurationRef());
    if (priorFrozen.kind() != FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW) throw invalid();
    ObjectNode priorDocument = priorFrozen.document();
    ObjectNode execution = object(priorDocument, "refinementExecution");
    ObjectNode priorPlanWire = object(execution, "plan");
    if (!isScopedBusinessViewPlan(priorPlanWire)
        || !priorPlanWire.path("privateImport").isNull()
        || !priorPlanWire.path("historicalReplay").isNull()
        || !priorPlanWire.path("reviewedSupplement").isNull()
        || !priorPlanWire.path("recordCorrectionPolicy").isNull()
        || !plan.baseCatalogCheckpoint()
            .equals(
                OntologyPublicationSupport.metadataModuleReference(
                    object(priorPlanWire, "baseCatalogCheckpoint")))
        || !object(plan.document(), "scope").equals(object(priorPlanWire, "scope"))
        || !object(execution, "executionBinding").equals(binding)
        || !object(priorDocument, "sourceBasis")
            .equals(sourceBasisNode(baseRequest.selectedSourceBasis()))
        || !object(priorDocument, "profile").equals(object(configuration.ontology(), "profile"))
        || !array(object(priorDocument, "selectedScope"), "taskRefs")
            .equals(array(object(plan.document(), "scope"), "taskRefs"))
        || !text(object(priorDocument, "manifest"), "fingerprint")
            .equals(priorInputs.manifestFingerprint())
        || !text(object(execution, "verifiedScope"), "receiptSha256")
            .equals(priorInputs.scopeSelection().receiptSha256())) {
      throw invalid();
    }
    ObjectNode priorBasePolicy = object(execution, "baseOutputPolicy");
    reopenFrozenBaseOutputModules(configuration, stores, priorBasePolicy);
    if (!object(priorBasePolicy, "artifactPolicyRegistryRef")
        .equals(
            object(
                object(
                    reopenFrozen(configuration, baseInputs.modelExecutionConfigurationRef())
                        .document(),
                    "outputControls"),
                "artifactPolicyRegistryRef"))) throw invalid();
    byte[] priorPolicyBytes =
        readBytes(
            canonicalFile(
                text(object(object(priorDocument, "normalizedConfig"), "policies"), "output")));
    CanonicalArtifactPolicyRegistry priorRegistry;
    try {
      priorRegistry =
          CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(priorPolicyBytes), CANONICAL);
    } catch (RuntimeException malformed) {
      throw invalid();
    }
    ObjectNode priorRegistryRef =
        referenceNode(
            new ArtifactReference(
                priorRegistry.reference().artifactId(), priorRegistry.reference().sha256()));
    if (!priorRegistryRef.equals(
        object(object(priorDocument, "outputControls"), "artifactPolicyRegistryRef"))) {
      throw invalid();
    }
    CanonicalModuleArtifactStore priorModules =
        new FileSystemCanonicalModuleArtifactStore(
            stores.store(), CANONICAL, priorRegistry, STORE_LIMITS);
    var publication = priorModules.reopen(first.priorV5Checkpoint());
    if (!first.priorV5Checkpoint().equals(publication.reference())
        || !"v5".equals(publication.receipt().moduleVersion())
        || !controlsNode(publication.receipt().controls())
            .equals(object(priorDocument, "outputControls"))) {
      throw invalid();
    }
    ObjectNode catalog =
        new OntologyArtifactReader(priorModules, stores.evidenceSteps(), baseModules)
            .reopenScopedRefined(first.priorV5Checkpoint())
            .toJson();
    ObjectNode inputWire = input.toJson();
    if (!catalog.path("sourceBasis").equals(inputWire.path("sourceBasis"))
        || !catalog.path("scope").equals(inputWire.path("scope"))
        || !catalog.path("baseCheckpoint").equals(inputWire.path("baseCheckpoint")))
      throw invalid();

    List<RefinementTaskPlan> selected = new ArrayList<>();
    for (JsonNode node : array(priorPlanWire, "tasks")) {
      RefinementTaskPlan task = RefinementTaskPlan.fromScoped(node);
      if (first.taskKey().equals(text(task.task(), "taskKey"))) selected.add(task);
    }
    if (selected.size() != 1 || selected.get(0).exactReuse() != null) throw invalid();
    ObjectNode priorBudgetNode = object(priorPlanWire, "budget");
    String priorPlanId = text(priorPlanWire, "planId");
    OntologyRefinementInput.Budget priorBudget =
        new OntologyRefinementInput.Budget(
            priorPlanId,
            positiveInt(priorBudgetNode, "maxStarts"),
            positiveInt(priorBudgetNode, "maxConcurrency"),
            0);
    OntologyRefinementInput priorInput =
        new OntologyArtifactReader(baseModules, stores.evidenceSteps(), baseModules)
            .openScopedRefinementBase(
                plan.baseCatalogCheckpoint(),
                baseRequest.selectedSourceBasis(),
                plan.scope(),
                priorBudget);
    if (!sha256(CANONICAL.encodeCanonical(priorInput.toJson()).copyToByteArray())
        .equals(text(execution, "inputSha256"))) throw invalid();
    RefinementPlan priorPlan =
        new RefinementPlan(
            plan.path(),
            priorPlanWire,
            text(execution, "planSha256"),
            priorPlanId,
            plan.baseCatalogCheckpoint(),
            plan.scope(),
            priorBudget,
            null,
            null,
            null,
            null,
            null,
            selected);
    AnalysisRunId baseId =
        ((org.sourceanalysis.app.artifact.AnalysisStepModuleAddress)
                plan.baseCatalogCheckpoint().address())
            .runId();
    List<OntologyRefinementInput.Task> tasks =
        verifyScopedRefinementTasks(
            configuration,
            stores,
            baseModules,
            baseId,
            priorPlan,
            priorInput,
            baseRequest.selectedSourceBasis(),
            stageRefs,
            binding);
    if (tasks.size() != 1) throw invalid();
    var task = tasks.get(0);
    var prepared =
        OntologyRefinementMaterial.prepareActual(
            task.verifiedActualInput(), task.verifiedSourceMap(), task);
    var request = prepared.request();
    ObjectNode expectedRequest = JsonNodeFactory.instance.objectNode();
    expectedRequest.put("schemaVersion", "ontology-refinement-request-v1");
    expectedRequest
        .put("taskId", request.taskId())
        .put("taskKind", request.taskKind())
        .put("systemInstructions", request.systemInstructions())
        .put(
            "inputBase64",
            Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()))
        .put(
            "schemaBase64",
            Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()))
        .put("maxOutputBytes", request.maxOutputBytes())
        .put("presentedUtf8Bytes", request.presentedUtf8Bytes());
    ObjectNode fingerprint = expectedRequest.deepCopy();
    fingerprint.remove(List.of("schemaVersion", "presentedUtf8Bytes"));
    fingerprint.set(
        "modelConfiguration", object(selected.get(0).task(), "modelConfiguration").deepCopy());
    fingerprint.set("frozenTask", selected.get(0).task());
    if (!first
        .inputFingerprint()
        .equals(sha256(CANONICAL.encodeCanonical(fingerprint).copyToByteArray()))) {
      throw invalid();
    }
    PrivateModelJobResultStore privateStore =
        new PrivateModelJobResultStore(
            configuration.journalDirectory(), priorId, "ontology-refinement");
    ObjectNode started =
        privateStore
            .readOntologyStarted(first.taskKey())
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    ObjectNode outcome =
        privateStore
            .readOntologyOutcome(first.taskKey())
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    ObjectNode metadata = object(outcome, "metadata");
    if (!first.startedSha256().equals(sha256(CANONICAL.encodeCanonical(started).copyToByteArray()))
        || !first
            .outcomeSha256()
            .equals(sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()))
        || !"ontology-refinement-started-v1".equals(text(started, "schemaVersion"))
        || !first.taskKey().equals(text(started, "taskKey"))
        || !"BUILD".equals(text(started, "kind"))
        || !first.inputFingerprint().equals(text(started, "inputFingerprint"))
        || !first.taskKey().equals(text(outcome, "taskKey"))
        || !"BUILD".equals(text(outcome, "kind"))
        || !first.inputFingerprint().equals(text(metadata, "inputFingerprint"))
        || !sameCanonical(object(outcome, "request"), expectedRequest)
        || !object(metadata, "frozenTask").equals(selected.get(0).task())
        || !object(metadata, "modelConfiguration").equals(object(started, "modelConfiguration"))
        || !object(metadata, "sourceMap").equals(prepared.sourceMap())
        || !object(metadata, "returnedRuntimeIdentity").equals(object(binding, "runtimeIdentity"))
        || !text(metadata, "providerBindingKey").equals(text(started, "providerBindingKey"))
        || !text(metadata, "quotaScope").equals(text(started, "quotaScope"))
        || !text(metadata, "providerBindingKey").equals(text(binding, "providerBindingKey"))
        || !text(metadata, "quotaScope").equals(text(binding, "quotaScope"))
        || !metadata.path("requestStarted").isBoolean()
        || !metadata.path("requestStarted").booleanValue()
        || !metadata.path("requestEnded").isBoolean()
        || !metadata.path("requestEnded").booleanValue()
        || !metadata.path("structureValid").isBoolean()
        || !metadata.path("structureValid").booleanValue()) {
      throw invalid();
    }
    StructuredModelRawCapture raw =
        privateStore
            .readOntologyRaw(first.taskKey())
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (raw.status() != StructuredModelRawCapture.Status.COMPLETE || raw.capturedUtf8() == null)
      throw invalid();
    byte[] rawBytes = raw.capturedUtf8().copyToByteArray();
    ObjectNode rawReceipt = object(outcome, "rawResponse");
    ObjectNode response = object(outcome, "response");
    if (!first.rawSha256().equals(sha256(rawBytes))
        || !"COMPLETE".equals(text(metadata, "rawCaptureStatus"))
        || !"COMPLETE".equals(text(rawReceipt, "status"))
        || rawReceipt.path("actualBytes").asLong(-1) != raw.actualBytes()
        || rawReceipt.path("retentionLimitBytes").asLong(-1) != raw.retentionLimitBytes()
        || !"ontology-refinement-response-v1".equals(text(response, "schemaVersion"))
        || !first.taskKey().equals(text(response, "taskKey"))
        || !CANONICAL.parseStrictJson(ImmutableBytes.copyOf(rawBytes)).equals(response))
      throw invalid();
    int logMatches = 0;
    for (JsonNode row : array(catalog, "rawArtifacts")) {
      if (first.taskKey().equals(row.path("taskRef").asText())
          && "ACTUAL_MODEL_RESPONSE_CAPTURED".equals(row.path("diagnostic").asText())) {
        if (!Arrays.equals(
            rawBytes, row.path("rawBytes").asText().getBytes(StandardCharsets.UTF_8)))
          throw invalid();
        logMatches++;
      }
    }
    if (logMatches != 1) throw invalid();
    Map<String, ObjectNode> originals = new LinkedHashMap<>();
    Map<String, Map<String, ObjectNode>> responseIndex = new LinkedHashMap<>();
    Map<String, Map<String, ObjectNode>> catalogIndex = new LinkedHashMap<>();
    for (var target : policy.targets()) {
      String category = target.category();
      if (!responseIndex.containsKey(category)) {
        responseIndex.put(category, uniqueKeyedRecords(array(response, category)));
        catalogIndex.put(
            category,
            uniqueKeyedRecords(array(catalog, "links".equals(category) ? "relations" : category)));
      }
      ObjectNode original = responseIndex.get(category).get(target.recordKey());
      ObjectNode effective = catalogIndex.get(category).get(target.recordKey());
      if (original == null
          || effective == null
          || !target
              .originalPreimageSha256()
              .equals(sha256(CANONICAL.encodeCanonical(original).copyToByteArray()))
          || !"CANDIDATE".equals(text(effective, "candidateState"))
          || !"NOT_ADOPTED".equals(text(effective, "adoptionState"))
          || !effective.path("adopted").isBoolean()
          || effective.path("adopted").booleanValue()
          || !effective.path("formallyAdmitted").isBoolean()
          || effective.path("formallyAdmitted").booleanValue()) throw invalid();
      var fields = original.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        if (!field.getValue().equals(effective.get(field.getKey()))) throw invalid();
      }
      JsonNode origins = catalog.path("metadata").path("responseLocalKeyOrigins");
      if (origins.isArray())
        for (JsonNode origin : origins) {
          if (first.taskKey().equals(origin.path("taskKey").asText())
              && category.equals(origin.path("category").asText())
              && target.recordKey().equals(origin.path("localKey").asText())) throw invalid();
        }
      for (var recipe : target.recipes()) {
        for (JsonNode source : array(recipe.taskTemplate(), "sourceMenu")) {
          boolean supportsOriginal = false;
          for (JsonNode support : array(original, "support")) {
            if (source.path("shortKey").equals(support.path("sourceKey"))) supportsOriginal = true;
          }
          if (!supportsOriginal) continue;
          boolean found = false;
          for (JsonNode priorSource : array(selected.get(0).task(), "sourceMenu")) {
            if (source.equals(priorSource)) found = true;
          }
          if (!found) throw invalid();
          String sourceRef = source.path("sourceRef").asText();
          JsonNode originalLocator = null;
          for (JsonNode locator : array(prepared.sourceMap(), "sourceLocators")) {
            if (sourceRef.equals(locator.path("unitRef").asText())) {
              if (originalLocator != null) throw invalid();
              originalLocator = locator;
            }
          }
          int locatorMatches = 0;
          for (JsonNode locator : array(recipe.sourceMap(), "sourceLocators")) {
            if (sourceRef.equals(locator.path("unitRef").asText())) {
              if (!locator.equals(originalLocator)) throw invalid();
              locatorMatches++;
            }
          }
          if (originalLocator == null || locatorMatches != 1) throw invalid();
        }
      }
      originals.put(target.stableIdentity(), original);
    }
    OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal =
        new OntologyRefinementExecutionContext.ScopedProtectedOriginal(
            first.priorV5Checkpoint(),
            priorModules,
            OntologyRefinementInput.EffectiveCatalog.reopen(catalog),
            OntologyRefinementInput.ReadingResult.reopen(outcome),
            privateStore);
    return new ScopedGeneratedOriginals(Map.copyOf(originals), protectedOriginal);
  }

  /** Same-process handoff only; execution rechecks the frozen policy and saved private receipt. */
  private record ScopedGeneratedOriginals(
      Map<String, ObjectNode> originals,
      OntologyRefinementExecutionContext.ScopedProtectedOriginal binding) {
    private ScopedGeneratedOriginals {
      originals = Map.copyOf(originals);
      binding = java.util.Objects.requireNonNull(binding, "protected original binding");
    }
  }

  private static Map<String, ObjectNode> uniqueKeyedRecords(ArrayNode records) {
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (JsonNode node : records) {
      if (!(node instanceof ObjectNode record)) throw invalid();
      String key = text(record, "key");
      if (result.putIfAbsent(key, record) != null) throw invalid();
    }
    return result;
  }

  private static List<OntologyRefinementInput.PreparedRead> preflightScopedGeneratedRecipes(
      OntologyRecordCorrectionPolicy policy,
      OntologyRefinementInput input,
      SelectedSourceBasis basis,
      VerifiedSourceTextSet texts,
      ObjectNode binding,
      Map<String, ObjectNode> originals) {
    List<OntologyRefinementInput.PreparedRead> result = new ArrayList<>();
    for (var target : policy.targets()) {
      ObjectNode original = originals.get(target.stableIdentity());
      if (original == null) throw invalid();
      for (var recipe : target.recipes()) {
        var read = OntologyRecordCorrectionLoop.prepareFrozenRecipe(target, recipe, texts);
        ObjectNode task = object(read.sourceMap(), "refinementTask");
        verifyRefinementTaskScope(
            task, input.scope(), OntologyPublicationSupport.sourceKeyFor(basis));
        verifyRefinementTaskModelConfiguration(task, binding);
        int matches = 0;
        for (JsonNode value : array(task, "candidateMenu")) {
          if (!(value instanceof ObjectNode candidate)) throw invalid();
          if (target.category().equals(text(candidate, "category"))
              && target.recordKey().equals(text(candidate, "key"))) {
            if (!original.equals(object(candidate, "record"))) throw invalid();
            int sourceMatches = 0;
            for (JsonNode facet : array(candidate, "sourceFacets")) {
              String sourceKey = facet.path("sourceKey").asText();
              if (!target.originalTaskKey().equals(facet.path("readingTaskKey").asText())
                  || sourceKey.isBlank()) continue;
              boolean inMenu = false;
              for (JsonNode source : array(task, "sourceMenu")) {
                if (sourceKey.equals(source.path("shortKey").asText())) inMenu = true;
              }
              boolean inOriginal = false;
              for (JsonNode support : array(original, "support")) {
                if (sourceKey.equals(support.path("sourceKey").asText())
                    && (!facet.has("quote") || facet.path("quote").equals(support.path("quote")))) {
                  inOriginal = true;
                }
              }
              if (inMenu && inOriginal) sourceMatches++;
            }
            if (sourceMatches != 1) throw invalid();
            matches++;
          } else {
            ObjectNode single = task.deepCopy();
            single.putArray("candidateMenu").add(candidate.deepCopy());
            verifyRefinementTaskCandidates(input, null, null, single);
          }
        }
        if (matches != 1) throw invalid();
        result.add(read);
      }
    }
    return List.copyOf(result);
  }

  /**
   * Reopens an exact prior formal catalog only when the SHA-bound review receipt names one.
   * Historical-replay remains the compatibility path for review packages that predate this private
   * receipt metadata.
   */
  private static OntologyRefinementInput.EffectiveCatalog reopenReviewedSupplementBaseline(
      OntologyRefinementInput input,
      ObjectNode packageWire,
      OpenedStores stores,
      CanonicalModuleArtifactStore refinementBaseModules) {
    ObjectNode receipt = object(packageWire, "receipt");
    if (!receipt.has("baselineCatalogCheckpoint")) {
      return null;
    }
    try {
      ModulePublicationReference checkpoint =
          OntologyPublicationSupport.metadataModuleReference(
              object(receipt, "baselineCatalogCheckpoint"));
      OntologyRefinementInput.EffectiveCatalog baseline =
          new OntologyArtifactReader(
                  stores.outputModules(), stores.evidenceSteps(), refinementBaseModules)
              .reopenRefined(checkpoint);
      verifyReviewedSupplementBaselineBinding(input, baseline, refinementBaseModules);
      return baseline;
    } catch (RuntimeException malformed) {
      throw invalid();
    }
  }

  /**
   * Retains the execution context's raw-artifact binding in addition to exact canonical identity.
   */
  private static void verifyReviewedSupplementBaselineBinding(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog baseline,
      CanonicalModuleArtifactStore refinementBaseModules) {
    ObjectNode inputWire = input.toJson();
    ObjectNode baselineWire = baseline.toJson();
    if (!sameCanonical(object(inputWire, "sourceBasis"), object(baselineWire, "sourceBasis"))
        || !sameCanonical(object(inputWire, "scope"), object(baselineWire, "scope"))
        || !sameCanonical(
            object(inputWire, "baseCheckpoint"), object(baselineWire, "baseCheckpoint"))) {
      throw invalid();
    }
    new OntologyRefinementExecutionContext(input, List.of(), baseline, refinementBaseModules)
        .baselineEffectiveCatalog();
  }

  private static OntologyReviewedSupplement verifiedReviewedSupplement(
      ObjectNode packageWire,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      VerifiedSourceTextSet sourceTexts,
      Path journalDirectory,
      OntologyRecordCorrectionPolicy correctionPolicy)
      throws IOException {
    if (historicalEffectiveCatalog == null || sourceTexts == null) {
      throw invalid();
    }
    try {
      verifyPersistedReviewedReadings(packageWire, journalDirectory);
      return correctionPolicy == null
          ? OntologyReviewedSupplement.verify(packageWire, historicalEffectiveCatalog, sourceTexts)
          : OntologyReviewedSupplement.verify(
              packageWire, historicalEffectiveCatalog, sourceTexts, correctionPolicy);
    } catch (RuntimeException malformed) {
      throw invalid();
    }
  }

  private static void verifyPersistedReviewedReadings(
      ObjectNode packageWire, Path journalDirectory) {
    Map<String, ObjectNode> readings = reviewedReadingsByTaskKey(array(packageWire, "readings"));
    Map<String, ObjectNode> captures = reviewedCapturesByTaskKey(array(packageWire, "rawCaptures"));
    ArrayNode savedReadings = array(object(packageWire, "receipt"), "savedReadings");
    if (!readings.keySet().equals(captures.keySet())) {
      throw invalid();
    }

    Set<String> receiptTaskKeys = new LinkedHashSet<>();
    for (JsonNode value : savedReadings) {
      if (!(value instanceof ObjectNode savedReading)) throw invalid();
      requireFields(savedReading, REVIEWED_SAVED_READING_FIELDS);
      String taskKey = text(savedReading, "taskKey");
      if (!receiptTaskKeys.add(taskKey)) {
        throw invalid();
      }
      AnalysisRunId priorRunId;
      try {
        priorRunId = AnalysisRunId.parse(text(savedReading, "priorRunId"));
      } catch (IllegalArgumentException malformed) {
        throw invalid();
      }
      String inputFingerprint = text(savedReading, "inputFingerprint");
      String outcomeSha256 = text(savedReading, "outcomeSha256");
      String rawSha256 = text(savedReading, "rawSha256");
      requireHash(inputFingerprint);
      requireHash(outcomeSha256);
      requireHash(rawSha256);
      ObjectNode packageReading = readings.get(taskKey);
      ObjectNode packageCapture = captures.get(taskKey);
      if (packageReading == null
          || packageCapture == null
          || !taskKey.equals(text(packageReading, "taskKey"))) {
        throw invalid();
      }

      PrivateModelJobResultStore store =
          new PrivateModelJobResultStore(journalDirectory, priorRunId, "ontology-refinement");
      ObjectNode savedOutcome =
          store.readOntologyOutcome(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
      if (!taskKey.equals(text(savedOutcome, "taskKey"))
          || !outcomeSha256.equals(
              sha256(CANONICAL.encodeCanonical(savedOutcome).copyToByteArray()))
          || !sameCanonicalReading(savedOutcome, packageReading)
          || !inputFingerprint.equals(text(object(savedOutcome, "metadata"), "inputFingerprint"))) {
        throw invalid();
      }
      StructuredModelRawCapture savedRaw =
          store.readOntologyRaw(taskKey).orElseThrow(OntologyConfiguredRuntime::invalid);
      if (savedRaw.status() != StructuredModelRawCapture.Status.COMPLETE
          || savedRaw.capturedUtf8() == null) {
        throw invalid();
      }
      byte[] savedRawBytes = savedRaw.capturedUtf8().copyToByteArray();
      if (!rawSha256.equals(sha256(savedRawBytes))
          || !Arrays.equals(savedRawBytes, capturedBytes(packageCapture))) {
        throw invalid();
      }
    }
    if (!receiptTaskKeys.equals(readings.keySet())) {
      throw invalid();
    }
  }

  private static Map<String, ObjectNode> reviewedReadingsByTaskKey(ArrayNode values) {
    Map<String, ObjectNode> readings = new LinkedHashMap<>();
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode reading)) throw invalid();
      if (readings.putIfAbsent(text(reading, "taskKey"), reading) != null) {
        throw invalid();
      }
    }
    return Map.copyOf(readings);
  }

  private static Map<String, ObjectNode> reviewedCapturesByTaskKey(ArrayNode values) {
    Map<String, ObjectNode> captures = new LinkedHashMap<>();
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode entry)) throw invalid();
      String taskKey = text(entry, "taskKey");
      ObjectNode capture = object(entry, "capture");
      if (captures.putIfAbsent(taskKey, capture) != null) {
        throw invalid();
      }
    }
    return Map.copyOf(captures);
  }

  private static boolean sameCanonicalReading(ObjectNode first, ObjectNode second) {
    return Arrays.equals(
        CANONICAL.encodeCanonical(first).copyToByteArray(),
        CANONICAL.encodeCanonical(second).copyToByteArray());
  }

  private static byte[] capturedBytes(ObjectNode capture) {
    try {
      return Base64.getDecoder().decode(text(capture, "capturedUtf8Base64"));
    } catch (IllegalArgumentException malformed) {
      throw invalid();
    }
  }

  /** Reopens only the exact prepared source already named by the frozen refinement base. */
  private static VerifiedSourceTextSet reopenRefinementSourceTexts(
      OpenedStores stores, SelectedSourceBasis basis) {
    if (basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1 || basis.preparedSource() == null) {
      throw invalid();
    }
    return refinementSourceReader(stores)
        .reopen(new VerifiedSourceInventoryReference(basis.preparedSource().publication()));
  }

  private static PreparedVerifiedSourceTextReader refinementSourceReader(OpenedStores stores) {
    PreparedSourceArchive archive = new PreparedSourceArchive(stores.preparedArchive());
    SourcePreparationReader sourceReader =
        new SourcePreparationReader(stores.sourceModules(), stores.sourceSteps(), archive);
    return new PreparedVerifiedSourceTextReader(sourceReader, archive);
  }

  private static RefinementBase reopenRefinementBase(
      Configuration configuration,
      OpenedStores stores,
      ModulePublicationReference firstRoundCheckpoint,
      RefinementPlan plan)
      throws IOException {
    if (firstRoundCheckpoint == null
        || !(plan.baseCatalogCheckpoint().address()
            instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress catalogAddress)
        || catalogAddress.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || catalogAddress.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(catalogAddress.moduleKey())) {
      throw invalid();
    }
    PersistedAnalysisRunRequest basePersisted =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), catalogAddress.runId());
    AnalysisRunRequest baseRequest = basePersisted.request();
    if (baseRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || baseRequest.ontologyInputs().operation() != OntologyRunInputs.Operation.CATALOG
        || !firstRoundCheckpoint.equals(baseRequest.ontologyInputs().firstRoundCheckpoint())) {
      throw invalid();
    }
    AnalysisRunOutput baseOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), catalogAddress.runId())
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (baseOutput.ontologyOutput() == null
        || baseOutput.ontologyOutput().kind()
            != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_CATALOG
        || !plan.baseCatalogCheckpoint().equals(baseOutput.ontologyOutput().catalogCheckpoint())
        || !baseRequest.selectedSourceBasis().equals(baseOutput.ontologyOutput().sourceBasis())) {
      throw invalid();
    }
    FrozenConfiguration baseFrozen =
        reopenFrozen(configuration, baseRequest.ontologyInputs().modelExecutionConfigurationRef());
    if (baseFrozen.kind() != FrozenConfigurationKind.USE_TASK_READING) throw invalid();
    ObjectNode basePolicies = object(object(baseFrozen.document(), "normalizedConfig"), "policies");
    Path declaredBaseOutputPolicy = canonicalFile(text(basePolicies, "output"));
    byte[] basePolicyBytes = readBytes(declaredBaseOutputPolicy);
    CanonicalArtifactPolicyRegistry basePoliciesRegistry;
    try {
      basePoliciesRegistry =
          CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(basePolicyBytes), CANONICAL);
    } catch (RuntimeException invalid) {
      throw invalid();
    }
    CanonicalModuleArtifactStore baseModules =
        new FileSystemCanonicalModuleArtifactStore(
            stores.store(), CANONICAL, basePoliciesRegistry, STORE_LIMITS);
    OntologyArtifactReader.OpenedRefinementBase opened =
        new OntologyArtifactReader(stores.outputModules(), stores.evidenceSteps(), baseModules)
            .openRefinementBase(
                plan.baseCatalogCheckpoint(),
                baseOutput.ontologyOutput().sourceBasis(),
                plan.scope(),
                plan.budget());
    if (!plan.baseCatalogCheckpoint().equals(opened.binding().reference())
        || !"v2".equals(opened.binding().receipt().moduleVersion())
        || !basePoliciesRegistry
            .reference()
            .equals(opened.binding().receipt().controls().artifactPolicyRegistryRef())) {
      throw invalid();
    }
    ObjectNode baseOutputPolicy =
        snapshotBaseOutputPolicy(configuration, basePolicyBytes, basePoliciesRegistry);
    return new RefinementBase(
        baseOutput.ontologyOutput().sourceBasis(),
        baseRequest.ontologyInputs(),
        opened.binding().receipt().controls(),
        baseModules,
        baseOutputPolicy,
        opened);
  }

  private static void verifyRefinementPublicInputs(
      OntologyRunInputs provisional,
      OntologyRunInputs base,
      ModulePublicationReference firstRoundCheckpoint,
      SelectedSourceBasis basis) {
    if (provisional.operation() != OntologyRunInputs.Operation.CATALOG
        || !firstRoundCheckpoint.equals(provisional.firstRoundCheckpoint())
        || !basis.equals(provisional.evidenceInput().expectedSourceBasis())
        || !provisional.evidenceInput().equals(base.evidenceInput())
        || !provisional.profile().equals(base.profile())
        || !provisional.manifestFingerprint().equals(base.manifestFingerprint())
        || !provisional.selectedTaskRefs().equals(base.selectedTaskRefs())
        || !firstRoundCheckpoint.equals(base.firstRoundCheckpoint())) {
      throw invalid();
    }
  }

  private static void verifyRefinementInput(
      OntologyRefinementInput input, RefinementPlan plan, SelectedSourceBasis basis) {
    SelectedSourceBasis inputBasis;
    try {
      inputBasis =
          OntologyPublicationSupport.metadataValue(input.sourceBasis(), SelectedSourceBasis.class);
    } catch (IllegalArgumentException invalid) {
      throw invalid();
    }
    if (!basis.equals(inputBasis)
        || !plan.scope().equals(input.scope())
        || !plan.budget().equals(input.budget())) {
      throw invalid();
    }
  }

  private static List<OntologyRefinementInput.Task> verifyRefinementTasks(
      OntologyRefinementInput input,
      RefinementPlan plan,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      OntologyReviewedSupplement reviewedSupplement,
      SelectedSourceBasis basis,
      VerifiedSourceTextSet sourceTexts,
      ObjectNode executionBinding) {
    if (plan.tasks().isEmpty()) {
      return List.of();
    }
    if (sourceTexts == null) {
      throw invalid();
    }
    String expectedSourceKey = OntologyPublicationSupport.sourceKeyFor(basis);
    List<OntologyRefinementInput.Task> verified = new ArrayList<>();
    for (RefinementTaskPlan planned : plan.tasks()) {
      if (!planned.hasMaterial()) {
        throw new IllegalStateException("REFINEMENT_VERIFIED_SOURCE_RECIPE_UNAVAILABLE");
      }
      ObjectNode task = planned.task();
      verifyRefinementTaskScope(task, input.scope(), expectedSourceKey);
      verifyRefinementTaskModelConfiguration(task, executionBinding);
      OntologyRefinementMaterial.verifyFrozenSourceRecipe(
          planned.actualInput(), planned.sourceMap(), task, sourceTexts);
      verifyRefinementTaskCandidates(input, historicalEffectiveCatalog, reviewedSupplement, task);
      verified.add(
          new OntologyRefinementInput.Task(task, planned.actualInput(), planned.sourceMap()));
    }
    return List.copyOf(verified);
  }

  /**
   * Replays the finite policy material builder while freezing and reopening v3. This makes a
   * correction-only plan bind its prompt/schema resources and rejects drift before any Provider
   * boundary. The prepared reads are digest inputs only; no correction attempt is dispatched.
   */
  private static List<OntologyRefinementInput.PreparedRead> preflightRecordCorrectionRecipes(
      OntologyRecordCorrectionPolicy policy,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      OntologyReviewedSupplement reviewedSupplement,
      SelectedSourceBasis basis,
      VerifiedSourceTextSet sourceTexts,
      ObjectNode executionBinding) {
    if (policy == null) return List.of();
    if (sourceTexts == null) throw invalid();
    String expectedSourceKey = OntologyPublicationSupport.sourceKeyFor(basis);
    List<OntologyRefinementInput.PreparedRead> prepared = new ArrayList<>();
    for (OntologyRecordCorrectionPolicy.Target target : policy.targets()) {
      for (OntologyRecordCorrectionPolicy.RoundRecipe recipe : target.recipes()) {
        OntologyRefinementInput.PreparedRead read =
            OntologyRecordCorrectionLoop.prepareFrozenRecipe(target, recipe, sourceTexts);
        ObjectNode task = object(read.sourceMap(), "refinementTask");
        verifyRefinementTaskScope(task, input.scope(), expectedSourceKey);
        verifyRefinementTaskModelConfiguration(task, executionBinding);
        verifyRefinementTaskCandidates(input, historicalEffectiveCatalog, reviewedSupplement, task);
        prepared.add(read);
      }
    }
    return List.copyOf(prepared);
  }

  private static Map<String, OntologyRefinementExecutionContext.ExactReuse> refinementExactReuses(
      RefinementPlan plan, List<OntologyRefinementInput.Task> verifiedTasks) {
    if (plan.tasks().size() != verifiedTasks.size()) {
      throw invalid();
    }
    Map<String, OntologyRefinementExecutionContext.ExactReuse> result = new LinkedHashMap<>();
    for (RefinementTaskPlan planned : plan.tasks()) {
      OntologyRefinementExecutionContext.ExactReuse receipt = planned.exactReuse();
      if (receipt == null) {
        continue;
      }
      String taskKey = text(planned.task(), "taskKey");
      if (!taskKey.equals(receipt.taskKey()) || result.putIfAbsent(taskKey, receipt) != null) {
        throw invalid();
      }
    }
    return Map.copyOf(result);
  }

  private static void verifyRefinementTaskScope(
      ObjectNode task, OntologyRefinementInput.Scope scope, String expectedSourceKey) {
    for (JsonNode taskRef : array(task, "scopeTaskRefs")) {
      if (!taskRef.isTextual() || !scope.taskRefs().contains(taskRef.textValue())) {
        throw invalid();
      }
    }
    for (JsonNode sourceNode : array(task, "sourceMenu")) {
      if (!(sourceNode instanceof ObjectNode source)) {
        throw invalid();
      }
      if (!scope.taskRefs().contains(text(source, "sourceTaskRef"))
          || !expectedSourceKey.equals(text(source, "sourceKey"))) {
        throw invalid();
      }
    }
  }

  private static void verifyRefinementTaskModelConfiguration(
      ObjectNode task, ObjectNode executionBinding) {
    ObjectNode configuration = object(task, "modelConfiguration");
    requireFields(configuration, Set.of("model", "reasoningEffort", "serviceTier", "fastMode"));
    if (!"default".equals(text(configuration, "serviceTier"))
        || !configuration.path("fastMode").isBoolean()
        || configuration.path("fastMode").booleanValue()) {
      throw invalid();
    }
    ObjectNode runtime = object(executionBinding, "runtimeIdentity");
    if (!text(configuration, "model").equals(text(runtime, "model"))
        || !text(configuration, "reasoningEffort").equals(text(runtime, "reasoningEffort"))) {
      throw invalid();
    }
  }

  private static void verifyRefinementTaskCandidates(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      OntologyReviewedSupplement reviewedSupplement,
      ObjectNode task) {
    ArrayNode candidates = array(task, "candidateMenu");
    LinkedHashSet<String> currentCanonicalTaskRefs = new LinkedHashSet<>();
    for (JsonNode candidateNode : candidates) {
      if (!(candidateNode instanceof ObjectNode candidate)) {
        throw invalid();
      }
      if (carriesCurrentCanonicalRecordAddress(candidate)) {
        currentCanonicalTaskRefs.add(text(candidate, "taskRef"));
      }
    }
    List<ObjectNode> currentCanonicalCandidates;
    try {
      currentCanonicalCandidates =
          currentCanonicalTaskRefs.isEmpty()
              ? List.of()
              : input.canonicalCandidateMenu(new ArrayList<>(currentCanonicalTaskRefs));
    } catch (IllegalArgumentException malformedCurrentRecord) {
      throw invalid();
    }

    for (JsonNode candidateNode : candidates) {
      if (!(candidateNode instanceof ObjectNode candidate)) {
        throw invalid();
      }
      if (carriesCurrentCanonicalRecordAddress(candidate)) {
        if (!OntologyRefinementInput.matchesCanonicalCandidate(currentCanonicalCandidates, candidate)) {
          throw invalid();
        }
        continue;
      }
      String category = text(candidate, "category");
      String key = text(candidate, "key");
      ObjectNode record = object(candidate, "record");
      if (!matchesCurrentHistoricalRecord(historicalEffectiveCatalog, category, key, record)
          && !matchesRawInputRecord(input, candidate, category, key, record)
          && !matchesReviewedReadingRecord(reviewedSupplement, candidate, record)) {
        throw invalid();
      }
    }
  }

  private static boolean carriesCurrentCanonicalRecordAddress(ObjectNode candidate) {
    JsonNode key = candidate.get("key");
    if (key != null && key.isTextual() && key.textValue().startsWith(RAW_RECORD_KEY_PREFIX)) {
      return true;
    }
    JsonNode shortKey = candidate.get("shortKey");
    if (shortKey != null
        && shortKey.isTextual()
        && shortKey.textValue().startsWith(RAW_CANDIDATE_KEY_PREFIX)) {
      return true;
    }
    JsonNode facets = candidate.get("sourceFacets");
    if (facets instanceof ObjectNode facet) {
      return CURRENT_CANONICAL_RECORD.equals(facet.path("sourceKind").asText());
    }
    if (!(facets instanceof ArrayNode values)) {
      return false;
    }
    for (JsonNode value : values) {
      if (value instanceof ObjectNode facet
          && CURRENT_CANONICAL_RECORD.equals(facet.path("sourceKind").asText())) {
        return true;
      }
    }
    return false;
  }

  private static boolean matchesReviewedReadingRecord(
      OntologyReviewedSupplement reviewedSupplement, ObjectNode candidate, ObjectNode record) {
    if (reviewedSupplement == null) {
      return false;
    }
    JsonNode facetsNode = candidate.get("sourceFacets");
    if (!(facetsNode instanceof ArrayNode facets)) {
      return false;
    }
    ObjectNode priorResponseFacet = null;
    for (JsonNode facetNode : facets) {
      if (!(facetNode instanceof ObjectNode facet)
          || !"REAL_PRIOR_LUNA_RESPONSE".equals(text(facet, "sourceKind"))) {
        continue;
      }
      if (priorResponseFacet != null) {
        return false;
      }
      priorResponseFacet = facet;
    }
    if (priorResponseFacet == null) {
      return false;
    }
    String readingTaskKey = text(priorResponseFacet, "readingTaskKey");
    String category = text(candidate, "category");
    String key = text(candidate, "key");
    if (readingTaskKey == null
        || category == null
        || key == null
        || !category.equals(text(priorResponseFacet, "category"))
        || !key.equals(text(priorResponseFacet, "recordKey"))) {
      return false;
    }
    return reviewedSupplement.containsReadingCandidate(readingTaskKey, record);
  }

  private static boolean matchesCurrentHistoricalRecord(
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      String category,
      String key,
      ObjectNode candidateRecord) {
    if (historicalEffectiveCatalog == null) {
      return false;
    }
    String collection = "links".equals(category) ? "relations" : category;
    JsonNode values = historicalEffectiveCatalog.toJson().get(collection);
    if (!(values instanceof ArrayNode records)) {
      return false;
    }
    for (JsonNode value : records) {
      if (value instanceof ObjectNode record
          && key.equals(record.path("key").asText())
          && candidateRecord.equals(record)) {
        return true;
      }
    }
    return false;
  }

  private static boolean matchesRawInputRecord(
      OntologyRefinementInput input,
      ObjectNode candidate,
      String category,
      String key,
      ObjectNode candidateRecord) {
    String taskRef = text(candidate, "taskRef");
    for (ObjectNode sourceRecord : input.records()) {
      if (!taskRef.equals(text(sourceRecord, "taskRef"))) {
        continue;
      }
      JsonNode payload = sourceRecord.get("payload");
      if (!(payload instanceof ObjectNode)) {
        continue;
      }
      for (JsonNode recordKeyNode : array(sourceRecord, "recordKeys")) {
        if (!(recordKeyNode instanceof ObjectNode recordKey)) {
          throw invalid();
        }
        if (!category.equals(text(recordKey, "category"))) {
          continue;
        }
        JsonNode raw = payload.at(text(recordKey, "path"));
        if (raw instanceof ObjectNode rawRecord
            && key.equals(rawRecord.path("key").asText())
            && candidateRecord.equals(rawRecord)) {
          return true;
        }
      }
    }
    return false;
  }

  private static ArtifactControls refinementOutputControls(
      ArtifactControls baseControls, OpenedStores stores) {
    return new ArtifactControls(
        baseControls.toolchainSha256(),
        baseControls.profileSha256(),
        baseControls.schemaBundleSha256(),
        baseControls.promptBundleSha256(),
        stores.outputPolicies().reference());
  }

  private static ObjectNode snapshotBaseOutputPolicy(
      Configuration configuration, byte[] bytes, CanonicalArtifactPolicyRegistry registry)
      throws IOException {
    String digest = sha256(bytes);
    Path directory =
        checkedDirectory(configuration.journalDirectory(), BASE_OUTPUT_POLICY_DIRECTORY);
    Path snapshot = directory.resolve(digest + ".json");
    if (Files.exists(snapshot, LinkOption.NOFOLLOW_LINKS)) {
      if (!Files.isRegularFile(snapshot, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(snapshot)
          || !Arrays.equals(bytes, Files.readAllBytes(snapshot))) {
        throw invalid();
      }
    } else {
      try {
        Files.write(snapshot, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
      } catch (java.nio.file.FileAlreadyExistsException raced) {
        if (!Arrays.equals(bytes, Files.readAllBytes(snapshot))) throw invalid();
      }
    }
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("snapshotFile", BASE_OUTPUT_POLICY_DIRECTORY + "/" + digest + ".json");
    result.put("sha256", digest);
    result.set(
        "artifactPolicyRegistryRef",
        referenceNode(
            new ArtifactReference(
                registry.reference().artifactId(), registry.reference().sha256())));
    return result;
  }

  private static Prepared prepareFoundation(
      Configuration configuration,
      OpenedStores stores,
      Target target,
      ModulePublicationReference firstRoundCheckpoint,
      boolean useFirstCheckpoint) {
    PreparedSource source = prepareSource(configuration, stores);
    SelectedSourceBasis basis = source.basis();

    OntologyRunInputs provisional =
        decodeInputs(
            configuration, target, basis, firstRoundCheckpoint, placeholderModelReference());
    PreparedEvidence evidence =
        prepareEvidence(
            stores,
            source,
            provisional.evidenceInput(),
            provisional.navigationPublication(),
            provisional.persistencePublication(),
            provisional.profile(),
            provisional.manifestFingerprint());
    OntologyEvidenceCorpus corpus = evidence.corpus();
    OntologyTaskManifest manifest = evidence.manifest();
    String manifestFingerprint = provisional.manifestFingerprint();
    requireSelectedScope(manifest, target, provisional.selectedTaskRefs());

    OntologyUseCheckpoint firstUseCheckpoint = null;
    if (target == Target.CATALOG) {
      if (firstRoundCheckpoint == null) {
        throw invalid();
      }
      if (useFirstCheckpoint) {
        firstUseCheckpoint =
            new OntologyCheckpointReader(stores.outputModules(), stores.evidenceSteps())
                .reopenUses(firstRoundCheckpoint, basis);
        verifyFirstUseRound(firstUseCheckpoint, provisional, manifest, manifestFingerprint);
      } else {
        verifyFirstRound(
            new OntologyCheckpointReader(stores.outputModules(), stores.evidenceSteps())
                .reopenSingles(firstRoundCheckpoint, basis),
            provisional,
            manifest,
            manifestFingerprint);
      }
    } else if (firstRoundCheckpoint != null) {
      throw invalid();
    }

    ArtifactControls outputControls =
        new ArtifactControls(
            provisional.evidenceInput().expectedControls().toolchainSha256(),
            Sha256Digest.parse(
                sha256(
                    CANONICAL
                        .encodeCanonical(configuration.ontology().get("profile"))
                        .copyToByteArray())),
            resourceDigest(
                List.of(
                    "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyWireContract.class",
                    "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySchemaFactory.class",
                    "/org/sourceanalysis/app/analysis/interpretation/ontology/PriorReferenceCatalog.class")),
            resourceDigest(
                List.of(
                    "/prompts/evidence-ontology/common.zh.txt",
                    "/prompts/evidence-ontology/single-entry.zh.txt",
                    "/prompts/evidence-ontology/entry-pair.zh.txt",
                    "/prompts/evidence-ontology/output-contract.zh.txt")),
            stores.outputPolicies().reference());
    ObjectNode frozen =
        frozenDocument(configuration, provisional, basis, manifestFingerprint, outputControls);
    return new Prepared(
        provisional, basis, corpus, outputControls, frozen, null, firstUseCheckpoint, null);
  }

  private static PreparedSource prepareSource(Configuration configuration, OpenedStores stores) {
    AnalysisStepPublicationReference configuredR0 =
        stepReference(object(configuration.source(), "preparedPublication"));
    SourcePreparationReader reader =
        new SourcePreparationReader(
            stores.sourceModules(),
            stores.sourceSteps(),
            new PreparedSourceArchive(configuration.preparedSourceArchive()));
    SelectedSourceBasis basis =
        SelectedSourceBasisProjector.fromPrepared(reader.reopen(configuredR0));
    if (basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1
        || !configuredR0.equals(basis.preparedSource().publication())
        || !stores
            .sourcePolicies()
            .reference()
            .equals(basis.preparedSource().artifactPolicyRegistryRef())) {
      throw invalid();
    }
    return new PreparedSource(configuredR0, reader, basis);
  }

  private static PreparedEvidence prepareEvidence(
      OpenedStores stores,
      PreparedSource source,
      OntologyMaterialInput input,
      ProgramGraphsReference navigation,
      AnalysisStepPublicationReference persistence,
      OntologyProfile profile,
      String fingerprint) {
    SelectedSourceBasis basis = source.basis();
    if (!basis.equals(input.expectedSourceBasis())
        || !stores
            .evidencePolicies()
            .reference()
            .equals(input.expectedControls().artifactPolicyRegistryRef())) {
      throw invalid();
    }
    OntologyEvidenceCorpus corpus =
        new OntologyMaterialAdapter(stores.evidenceModules(), stores.evidenceSteps(), () -> basis)
            .reopen(input);
    corpus =
        hydrateTechnicalSupport(
            navigation, persistence, basis, source.publication(), source.reader(), stores, corpus);
    OntologyTaskManifest manifest = OntologyTaskPlanner.plan(corpus, profile);
    if (!sha256(manifest.canonicalJson().copyToByteArray()).equals(fingerprint)) {
      throw new OntologyInputFailure("ONTOLOGY_MANIFEST_FINGERPRINT_MISMATCH");
    }
    return new PreparedEvidence(corpus, manifest);
  }

  /** Prepares scoped material without creating a queueable run input. */
  private static ScopedPreparation prepareScopedSingle(
      Configuration configuration, OpenedStores stores, Target target) {
    PreparedSource source = prepareSource(configuration, stores);
    ObjectNode ontology = configuration.ontology();
    ObjectNode evidence = object(ontology, "evidenceInput");
    requireFields(
        evidence,
        Set.of(
            "step05Reference",
            "expectedRunId",
            "independentlySelectedBasis",
            "expectedControls",
            "entrySchema"));
    ObjectNode profileNode = object(ontology, "profile");
    requireFields(
        profileNode,
        Arrays.stream(OntologyProfile.class.getRecordComponents())
            .map(component -> component.getName())
            .collect(java.util.stream.Collectors.toUnmodifiableSet()));
    try {
      OntologyMaterialInput input =
          new OntologyMaterialInput(
              stepReference(object(evidence, "step05Reference")),
              AnalysisRunId.parse(text(evidence, "expectedRunId")),
              OntologyRuntimeCodec.decodeSelectedSourceBasis(
                  object(evidence, "independentlySelectedBasis")),
              JSON.treeToValue(object(evidence, "expectedControls"), ArtifactControls.class),
              text(evidence, "entrySchema"));
      JsonNode navigationNode = ontology.get("navigationPublication");
      JsonNode persistenceNode = ontology.get("persistencePublication");
      ProgramGraphsReference navigation =
          navigationNode.isNull()
              ? null
              : JSON.treeToValue(navigationNode, ProgramGraphsReference.class);
      AnalysisStepPublicationReference persistence =
          persistenceNode.isNull()
              ? null
              : stepReference(object(ontology, "persistencePublication"));
      if ((navigation == null) != (persistence == null)
          || (persistence != null
              && persistence.address().analysisStepKey() != AnalysisStepKey.PROVEN_CODE_FACTS)) {
        throw invalid();
      }
      OntologyProfile profile = JSON.treeToValue(profileNode, OntologyProfile.class);
      String fingerprint = text(ontology, "manifestFingerprint");
      if (!fingerprint.matches("[0-9a-f]{64}")) throw invalid();
      List<String> singles = selectedTaskRefs(ontology, Target.SINGLE, true);
      List<String> pairs = selectedTaskRefs(ontology, Target.CATALOG, true);
      PreparedEvidence prepared =
          prepareEvidence(stores, source, input, navigation, persistence, profile, fingerprint);
      requireSelectedScope(prepared.manifest(), Target.SINGLE, Set.copyOf(singles), true);
      List<String> refs = singles;
      if (target == Target.CATALOG) {
        requireSelectedScope(prepared.manifest(), Target.CATALOG, Set.copyOf(pairs), true);
        java.util.TreeSet<String> union = new java.util.TreeSet<>(singles);
        for (String pair : pairs) if (!union.add(pair)) throw invalid();
        refs = List.copyOf(union);
      }
      return new ScopedPreparation(
          source.basis(),
          prepared.corpus(),
          input,
          navigation,
          persistence,
          profile,
          fingerprint,
          refs);
    } catch (OntologyInputFailure inputFailure) {
      throw inputFailure;
    } catch (com.fasterxml.jackson.core.JsonProcessingException | RuntimeException malformed) {
      throw invalid();
    }
  }

  /** Resolves a page scope against the complete saved use graph before freezing or queueing. */
  private static Prepared prepareScoped(
      Configuration configuration, OpenedStores stores, Arguments arguments) throws IOException {
    return prepareScoped(configuration, stores, arguments, null, null, null,
        arguments.affectedTaskRefs().isEmpty()
            ? org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1 : null,
        arguments.affectedTaskRefs().isEmpty());
  }

  private static Prepared prepareScoped(
      Configuration configuration,
      OpenedStores stores,
      Arguments arguments,
      ObjectNode savedUseExecution,
      List<String> savedOldRefs, String savedProtocol, String projectionRule, boolean firstLayerV2)
      throws IOException {
    if (!arguments.scoped()
        || arguments.target() == Target.REFINEMENT
        || arguments.maxStarts() <= 0) {
      throw invalid();
    }
    ScopedPreparation foundation = prepareScopedSingle(configuration, stores, arguments.target());
    List<String> oldRefs = savedOldRefs == null ? foundation.explicitOldTaskRefs() : savedOldRefs;
    FrontendPreparation frontend = frontendPreparation(foundation.corpus(), savedUseExecution);
    OntologyEvidenceCorpus corpus =
        withFrontendDependencies(foundation.corpus(), frontend.dependencies());
    OntologyUseExecutionPreparation.Prepared usePrepared =
        firstLayerV2
            ? OntologyUseExecutionPreparation.prepareSourceAlignedV2(corpus, foundation.profile(), frontend.tool())
            : OntologyUseExecutionPreparation.prepareSourceAligned(corpus, foundation.profile(), frontend.tool());
    UseTaskManifest manifest = usePrepared.manifest();
    if (!foundation.manifestFingerprint().equals(manifest.oldManifestFingerprint())
        || !corpus.sourceKey().equals(manifest.sourceKey())) {
      throw invalid();
    }
    var selection =
        OntologyTaskPlanner.selectFrontendUses(
            usePrepared.materials(), manifest, Set.copyOf(arguments.includeEntryIds()));
    if (!selection.gaps().isEmpty()) throw invalid();
    String sourceBasisSha =
        sha256(
            CANONICAL
                .encodeCanonical(
                    OntologyRuntimeCodec.encodeSelectedSourceBasis(foundation.sourceBasis()))
                .copyToByteArray());
    List<String> completeEntryIds = selection.entryIds().stream().sorted().toList();
    var readingBudget =
        new PrivateModelJobResultStore(
                configuration.journalDirectory(),
                foundation.evidenceInput().expectedRunId(),
                "ontology-single-entry")
            .bindOntologyReadingBudget(
                sourceBasisSha,
                completeEntryIds,
                arguments.maxStarts(),
                Math.min(8, arguments.maxStarts()));
    if (configuration.maxConcurrentJobs() > readingBudget.maxConcurrency()) throw invalid();
    var budgetProof =
        new OntologyUseExecutionContext.ScopedReadingBudgetProof(
            configuration.journalDirectory(),
            readingBudget.cohortId(),
            readingBudget.sourceBasisSha256(),
            readingBudget.entryIds(),
            readingBudget.maxStarts(),
            configuration.maxConcurrentJobs(),
            readingBudget.maxConcurrency(),
            configuration.provider().quotaScope());

    java.util.TreeSet<String> refs =
        scopedRefs(manifest, selection.directTaskRefs(), oldRefs, arguments.target());
    if (oldRefs.isEmpty() && !List.copyOf(refs).equals(selection.taskRefs())) throw invalid();
    if (refs.isEmpty()) throw invalid();
    List<UseTaskManifest.Task> expanded = refs.stream().map(manifest::task).toList();
    String protocol = scopedProtocol(arguments.target(), arguments.readingKind(), expanded, arguments.affectedTaskRefs());
    if (savedProtocol != null) {
      String legacy = ReferenceReadingCapability.previouslyFrozenCorroborationProtocol(protocol);
      if (!savedProtocol.equals(protocol) && !savedProtocol.equals(legacy)) throw invalid();
      protocol = savedProtocol;
    }
    List<OntologyUseKind> stageKinds =
        scopedStageKinds(arguments.target(), arguments.readingKind(), expanded);
    ReferenceReadingCapability referenceCapability =
        ReferenceReadingCapability.forScopedOrchestration(protocol);
    if (!arguments.affectedTaskRefs().isEmpty()) {
      validateAffectedSelection(
          arguments.affectedTaskRefs(), List.copyOf(refs), manifest,
          arguments.target(), arguments.readingKind());
    }
    if (arguments.prerequisiteRunIds().isEmpty()
        && stageKinds.stream()
            .anyMatch(
                kind ->
                    kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING))
      throw invalid();
    Set<String> priorTaskRefs = new java.util.LinkedHashSet<>();
    boolean affectedMixedBusiness = arguments.target() == Target.CATALOG
        && arguments.readingKind() == null && !arguments.affectedTaskRefs().isEmpty()
        && arguments.affectedTaskRefs().stream()
            .anyMatch(ref -> manifest.task(ref).kind() == OntologyUseKind.BUSINESS_BINDING);
    List<OntologyRunInputs.PrerequisiteRun> prerequisites =
        resolveScopedPrerequisites(
            configuration,
            stores,
            arguments.prerequisiteRunIds(),
            foundation,
            manifest,
            arguments.target() == Target.CATALOG
                && (arguments.readingKind() == OntologyUseKind.BUSINESS_BINDING || affectedMixedBusiness),
            priorTaskRefs);
    if (affectedMixedBusiness) {
      Set<String> currentStage = Set.copyOf(arguments.affectedTaskRefs());
      if (currentStage.stream().anyMatch(priorTaskRefs::contains)) throw invalid();
      for (String ref : currentStage) {
        if (manifest.task(ref).kind() != OntologyUseKind.BUSINESS_BINDING) continue;
        for (String dependency : manifest.task(ref).dependencyTaskRefs()) {
          if (manifest.task(dependency).kind() == OntologyUseKind.REFERENCE
              && !currentStage.contains(dependency) && !priorTaskRefs.contains(dependency))
            throw invalid();
        }
      }
    }
    ObjectNode receipt = selection.receipt();
    String receiptSha = sha256(CANONICAL.encodeCanonical(receipt).copyToByteArray());
    OntologyRunInputs inputs =
        decodeInputs(
            configuration,
            arguments.target(),
            foundation.sourceBasis(),
            null,
            placeholderModelReference(),
            List.copyOf(refs),
            new OntologyRunInputs.ScopedSelection(
                "FRONTEND_REGISTERED", receiptSha, arguments.readingKind(), prerequisites));
    if (!inputs.evidenceInput().equals(foundation.evidenceInput())
        || !java.util.Objects.equals(
            inputs.navigationPublication(), foundation.navigationPublication())
        || !java.util.Objects.equals(
            inputs.persistencePublication(), foundation.persistencePublication())
        || !inputs.profile().equals(foundation.profile())
        || !inputs.manifestFingerprint().equals(foundation.manifestFingerprint())
        || !inputs.evidenceInput().expectedSourceBasis().equals(foundation.sourceBasis())
        || !inputs.selectedTaskRefs().equals(refs)) {
      throw invalid();
    }
    boolean fastScoped =
        savedUseExecution == null
            ? arguments.fastScoped()
            : "fast".equals(text(object(savedUseExecution, "executionBinding"), "serviceTier"));
    ProviderExecutionIdentity provider = providerExecutionIdentity(configuration, true, fastScoped);
    ObjectNode executionBinding = provider.identity();
    VerifiedSourceTextSet verifiedTexts = null;
    if (arguments.target() == Target.CATALOG && arguments.affectedTaskRefs().stream()
        .anyMatch(ref -> manifest.task(ref).kind() == OntologyUseKind.REFERENCE
            || manifest.task(ref).kind() == OntologyUseKind.BUSINESS_BINDING)) {
      verifiedTexts = corpus.sourceSupport().isPresent() ? corpus.sourceSupport().get().sources()
          : reopenRefinementSourceTexts(stores, foundation.sourceBasis());
    }
    OntologyUseExecutionContext useContext =
        new OntologyUseExecutionContext(
            corpus,
            usePrepared.materials(),
            manifest,
            expanded,
            frontend.toolIdentity(),
            executionBinding,
            executionBinding,
            null,
            new OntologyUseExecutionContext.ScopedBinding(
                selection,
                oldRefs,
                List.copyOf(refs),
                arguments.readingKind(),
                receiptSha,
                budgetProof,
                arguments.affectedTaskRefs(),
                referenceCapability.corroborationPrompt() == null
                    ? ReferenceReadingCapability.PRIOR_CORROBORATION.referenceProtocol()
                    : referenceCapability.referenceProtocol(),
                projectionRule,
                firstLayerV2 ? org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2 : null,
                configuration.semanticUsePublication()),
            verifiedTexts);
    ArtifactControls controls =
        useTaskOutputControls(configuration, stores, inputs, frontend, stageKinds,
            referenceCapability);
    ObjectNode frozen =
        freezeUseTaskConfiguration(
            configuration,
            inputs,
            foundation.sourceBasis(),
            foundation.manifestFingerprint(),
            controls,
            manifest,
            expanded,
            frontend,
            executionBinding,
            provider.realPath());
    object(frozen, "useExecution").set("resourceDigests", useResourceDigests(stageKinds, referenceCapability));
    frozen.put("schemaVersion", configuration.semanticUsePublication()
        ? OntologyUsePublicationContract.EXECUTION_CONFIGURATION : arguments.affectedTaskRefs().isEmpty()
        ? firstLayerV2 ? SOURCE_BOUND_FIRST_LAYER_VALIDATION_SCHEMA : projectionRule == null ? SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA : PROJECTED_SCOPED_USE_READING_SCHEMA : AFFECTED_SCOPED_TASK_READING_SCHEMA);
    if (projectionRule != null) frozen.putObject("modelEvidenceProjection").put("ruleVersion", projectionRule);
    if (firstLayerV2) {
      ObjectNode rules = frozen.putObject("firstLayerRules");
      rules.put("materialProjection", org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_MATERIAL_V2);
      rules.put("validationPolicy", org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    }
    frozen.putNull("refinementExecution");
    ObjectNode orchestration = frozen.putObject("orchestration");
    ObjectNode scope = orchestration.putObject("scope");
    scope.put("mode", "FRONTEND_REGISTERED");
    arguments.includeEntryIds().stream().sorted().forEach(scope.putArray("includeEntryIds")::add);
    oldRefs.forEach(scope.putArray("explicitLegacyTaskRefs")::add);
    scope.set("receipt", receipt.deepCopy());
    ArrayNode selected = JsonNodeFactory.instance.arrayNode();
    refs.forEach(selected::add);
    scope.put(
        "selectedTaskRefsSha256", sha256(CANONICAL.encodeCanonical(selected).copyToByteArray()));
    if (!arguments.affectedTaskRefs().isEmpty())
      arguments.affectedTaskRefs().forEach(scope.putArray("affectedTaskRefs")::add);
    if (arguments.readingKind() == null) orchestration.putNull("readingKind");
    else orchestration.put("readingKind", arguments.readingKind().name());
    orchestration.set(
        "prerequisiteRuns", OntologyRuntimeCodec.prerequisiteRunsToJson(prerequisites));
    orchestration.put("modelProtocol", protocol);
    ObjectNode budget = orchestration.putObject("budget");
    budget.put("maxStarts", arguments.maxStarts());
    budget.put("maxConcurrency", configuration.maxConcurrentJobs());
    budget.put("quotaScope", configuration.provider().quotaScope());
    budget.put("cohortId", readingBudget.cohortId());
    budget.put("sourceBasisSha256", readingBudget.sourceBasisSha256());
    readingBudget.entryIds().forEach(budget.putArray("completeGeneratedEntryIds")::add);
    budget.put("cohortMaxConcurrency", readingBudget.maxConcurrency());
    ObjectNode identity = orchestration.putObject("identity");
    identity.put("sourceKey", manifest.sourceKey());
    identity.put("materialFingerprint", manifest.materialFingerprint());
    identity.put("useManifestSha256", manifest.canonicalSha256());
    identity.put("scopeReceiptSha256", receiptSha);
    identity.put(
        "executionBindingSha256",
        sha256(CANONICAL.encodeCanonical(executionBinding).copyToByteArray()));
    if (!arguments.affectedTaskRefs().isEmpty()) validateFrozenAffectedScopedTaskReading(frozen);
    else if (firstLayerV2) validateFrozenSourceBoundFirstLayerValidation(frozen);
    else if (projectionRule != null) validateFrozenProjectedScopedUseReading(frozen);
    return new Prepared(
        inputs, foundation.sourceBasis(), corpus, controls, frozen, useContext, null, null);
  }

  private static void validateAffectedSelection(
      List<String> affected, List<String> selected, UseTaskManifest manifest,
      Target target, OntologyUseKind kind) {
    if (affected.isEmpty() || !selected.containsAll(affected)) throw invalid();
    String previous = null;
    for (String ref : affected) {
      if (ref == null || ref.isBlank() || (previous != null && previous.compareTo(ref) >= 0))
        throw invalid();
      OntologyUseKind actual = manifest.task(ref).kind();
      if (kind != null ? actual != kind
          : target == Target.SINGLE ? actual != OntologyUseKind.LOCAL
          : actual == OntologyUseKind.LOCAL) throw invalid();
      previous = ref;
    }
  }

  private static java.util.TreeSet<String> scopedRefs(
      UseTaskManifest manifest, List<String> directRefs, List<String> oldRefs, Target target) {
    Set<String> allowed = null;
    if (!oldRefs.isEmpty()) {
      allowed = new java.util.HashSet<>();
      for (UseTaskManifest.Task task : manifest.expandLegacyRoots(oldRefs))
        allowed.add(task.taskRef());
    }
    java.util.TreeSet<String> refs = new java.util.TreeSet<>();
    for (String ref : directRefs) {
      manifest.task(ref);
      if (allowed == null || allowed.contains(ref)) refs.add(ref);
    }
    java.util.ArrayDeque<String> pending = new java.util.ArrayDeque<>(refs);
    while (!pending.isEmpty()) {
      for (String dependency : manifest.task(pending.removeFirst()).dependencyTaskRefs()) {
        manifest.task(dependency);
        if (refs.add(dependency)) pending.addLast(dependency);
      }
    }
    return refs;
  }

  private static String scopedProtocol(
      Target target, OntologyUseKind kind, List<UseTaskManifest.Task> selected, List<String> affected) {
    if (target == Target.REFINEMENT
        || (kind != null && ((target == Target.SINGLE) != (kind == OntologyUseKind.LOCAL))))
      throw invalid();
    List<UseTaskManifest.Task> stage =
        selected.stream()
            .filter(
                task ->
                    kind != null
                        ? task.kind() == kind
                        : target == Target.SINGLE
                            ? task.kind() == OntologyUseKind.LOCAL
                            : task.kind() != OntologyUseKind.LOCAL)
            .toList();
    if (stage.isEmpty()) throw invalid();
    if (stage.stream()
        .anyMatch(
            task ->
                task.kind() == OntologyUseKind.COMPUTATION && !task.dependencyTaskRefs().isEmpty()))
      throw invalid();
    List<OntologyUseKind> kinds =
        stage.stream().map(UseTaskManifest.Task::kind).distinct().toList();
    boolean needsGroupedCorroboration = !affected.isEmpty() && selected.stream().anyMatch(task ->
        affected.contains(task.taskRef()) && task.kind() == OntologyUseKind.REFERENCE);
    if (kinds.size() > 1) return needsGroupedCorroboration
        ? ReferenceReadingCapability.GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION.catalogProtocol()
        : "urn:sourceanalysis:ontology-scoped-catalog-v2";
    return switch (kinds.get(0)) {
      case LOCAL -> "urn:sourceanalysis:ontology-local-response-v1";
      case COMPUTATION -> "urn:sourceanalysis:ontology-computation-response-v1";
      case REFERENCE -> needsGroupedCorroboration
          ? ReferenceReadingCapability.GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION.referenceProtocol()
          : ReferenceReadingCapability.SCOPED_ENDPOINTS.referenceProtocol();
      case BUSINESS_BINDING -> "urn:sourceanalysis:ontology-business-binding-response-v2";
    };
  }

  private static List<OntologyUseKind> scopedStageKinds(
      Target target, OntologyUseKind kind, List<UseTaskManifest.Task> selected) {
    return selected.stream()
        .map(UseTaskManifest.Task::kind)
        .filter(
            value ->
                kind != null
                    ? value == kind
                    : target == Target.SINGLE
                        ? value == OntologyUseKind.LOCAL
                        : value != OntologyUseKind.LOCAL)
        .distinct()
        .toList();
  }

  /** Uses only the already authenticated frozen task graph, without reopening an artifact. */
  private static Set<OntologyUseKind> scopedSummaryKinds(ObjectNode frozen, OntologyRunInputs inputs) {
    ObjectNode orchestration = object(frozen, "orchestration");
    ObjectNode scope = object(orchestration, "scope");
    Set<String> selected = scope.has("affectedTaskRefs")
        ? Set.copyOf(strictSortedStrings(array(scope, "affectedTaskRefs")))
        : inputs.selectedTaskRefs();
    Set<String> seen = new java.util.HashSet<>();
    Set<OntologyUseKind> kinds = new LinkedHashSet<>();
    for (JsonNode task : array(object(object(frozen, "useExecution"), "useManifest"), "tasks")) {
      String ref = task.path("taskRef").asText();
      if (!selected.contains(ref)) continue;
      seen.add(ref);
      OntologyUseKind kind = OntologyUseKind.valueOf(task.path("kind").asText());
      if (inputs.scopeSelection().readingKind() != null
          ? kind == inputs.scopeSelection().readingKind()
          : inputs.operation() == OntologyRunInputs.Operation.SINGLE
              ? kind == OntologyUseKind.LOCAL : kind != OntologyUseKind.LOCAL) kinds.add(kind);
    }
    if (!seen.equals(selected)) throw invalid();
    return Set.copyOf(kinds);
  }

  private static List<OntologyRunInputs.PrerequisiteRun> resolveScopedPrerequisites(
      Configuration configuration,
      OpenedStores stores,
      List<AnalysisRunId> ids,
      ScopedPreparation foundation,
      UseTaskManifest manifest,
      boolean businessBinding,
      Set<String> priorTaskRefs)
      throws IOException {
    List<OntologyRunInputs.PrerequisiteRun> result = new ArrayList<>();
    CanonicalModuleArtifactStore prerequisiteModules = scopedPrerequisiteStore(
        configuration, stores, ids, foundation.sourceBasis());
    for (AnalysisRunId id : ids) {
      PersistedAnalysisRunRequest saved =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), id);
      AnalysisRunRequest request = saved.request();
      JsonNode savedRequestJson = CANONICAL.parseStrictJson(saved.canonicalJson());
      if (!OntologyRuntimeCodec.SCOPED_REQUEST_SCHEMA.equals(
              savedRequestJson.path("schemaVersion").asText())
          || saved.analysisRun().lifecycleState()
              != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || (request.ontologyInputs().operation() != OntologyRunInputs.Operation.SINGLE
              && (!businessBinding
                  || request.ontologyInputs().operation() != OntologyRunInputs.Operation.CATALOG))
          || request.ontologyInputs().scopeSelection() == null
          || request.ontologyInputs().firstRoundCheckpoint() != null
          || !request.selectedSourceBasis().equals(foundation.sourceBasis())
          || !request
              .ontologyInputs()
              .evidenceInput()
              .step05Reference()
              .equals(foundation.evidenceInput().step05Reference())) throw invalid();
      FrozenConfiguration priorFrozen =
          reopenFrozen(configuration, request.ontologyInputs().modelExecutionConfigurationRef());
      if ((!isStandardScopedVersion(priorFrozen.kind()) && !isAffectedVersion(priorFrozen.kind()))
          || !object(priorFrozen.document(), "sourceBasis")
              .equals(OntologyRuntimeCodec.encodeSelectedSourceBasis(request.selectedSourceBasis()))
          || !array(object(priorFrozen.document(), "selectedScope"), "taskRefs")
              .equals(
                  ONTOLOGY_CODEC
                      .requestJson(request)
                      .path("ontologyInputs")
                      .path("selectedTaskRefs"))
          || !text(
                  object(object(priorFrozen.document(), "orchestration"), "identity"),
                  "scopeReceiptSha256")
              .equals(request.ontologyInputs().scopeSelection().receiptSha256())) throw invalid();
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), id)
              .orElseThrow(OntologyConfiguredRuntime::invalid);
      if (request.ontologyInputs().operation() == OntologyRunInputs.Operation.CATALOG) {
        result.add(
            resolveScopedCatalogPrerequisite(
                configuration, stores, prerequisiteModules, id, foundation, manifest, request, priorFrozen, output, priorTaskRefs));
        continue;
      }
      if (output.ontologyOutput() == null
          || output.ontologyOutput().kind()
              != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE
          || output.ontologyOutput().catalogCheckpoint() != null
          || !output.ontologyOutput().sourceBasis().equals(foundation.sourceBasis())
          || !output
              .ontologyOutput()
              .evidencePublication()
              .equals(foundation.evidenceInput().step05Reference())
          || !output
              .ontologyOutput()
              .manifestFingerprint()
              .equals(request.ontologyInputs().manifestFingerprint())
          || output.ontologyOutput().singleCheckpoint() == null
          || !(output.ontologyOutput().singleCheckpoint().address()
              instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
          || !id.equals(address.runId())) throw invalid();
      OntologyUseCheckpoint checkpoint =
          new OntologyCheckpointReader(prerequisiteModules, stores.evidenceSteps(), refinementSourceReader(stores),
              scopedProjectionVerifier(stores.store(), configuration.journalDirectory()))
              .reopenUses(output.ontologyOutput().singleCheckpoint(), foundation.sourceBasis());
      if (checkpoint.verifiedCheckpointReceipt() == null
          || !scopedPublicationProducer(priorFrozen)
              .equals(checkpoint.verifiedCheckpointReceipt().moduleVersion())
          || !checkpoint.evidencePublication().equals(foundation.evidenceInput().step05Reference())
          || !checkpoint.sourceBasis().equals(foundation.sourceBasis())
          || !checkpoint.manifest().sourceKey().equals(manifest.sourceKey())
          || !checkpoint.manifest().canonicalSha256().equals(manifest.canonicalSha256())
          || !text(object(priorFrozen.document(), "useExecution"), "useManifestSha256")
              .equals(manifest.canonicalSha256())) throw invalid();
      var verifiedScope = checkpoint.verifiedScopedSelection();
      var savedScope = request.ontologyInputs().scopeSelection();
      List<String> savedFinalRefs =
          request.ontologyInputs().selectedTaskRefs().stream().sorted().toList();
      List<String> savedLocalRefs =
          savedFinalRefs.stream()
              .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL)
              .toList();
      if (isAffectedVersion(priorFrozen.kind())) {
        savedLocalRefs = priorAffectedStage(priorFrozen, savedFinalRefs, manifest, OntologyUseKind.LOCAL);
      }
      JsonNode savedKind =
          savedScope.readingKind() == null
              ? JsonNodeFactory.instance.nullNode()
              : JsonNodeFactory.instance.textNode(savedScope.readingKind().name());
      if (verifiedScope == null
          || !verifiedScope.scopeReceiptSha256().equals(savedScope.receiptSha256())
          || !verifiedScope.finalTaskRefs().equals(savedFinalRefs)
          || !verifiedScope.stageTaskRefs().equals(savedLocalRefs)
          || !java.util.Objects.equals(verifiedScope.readingKind(), savedScope.readingKind())
          || !"SINGLE".equals(text(object(priorFrozen.document(), "selectedScope"), "operation"))
          || !savedKind.equals(object(priorFrozen.document(), "orchestration").get("readingKind")))
        throw invalid();
      List<String> refs =
          checkpoint.publishedOutcomes().stream()
              .map(outcome -> outcome.taskRef())
              .sorted()
              .distinct()
              .toList();
      if (refs.size() != checkpoint.publishedOutcomes().size() || !refs.equals(savedLocalRefs)
          || checkpoint.publishedOutcomes().stream().anyMatch(value -> value.kind() != OntologyUseKind.LOCAL)) throw invalid();
      for (String ref : refs) if (!priorTaskRefs.add(ref)) throw invalid();
      ArrayNode refJson = JsonNodeFactory.instance.arrayNode();
      refs.forEach(refJson::add);
      result.add(
          new OntologyRunInputs.PrerequisiteRun(
              id,
              checkpoint.checkpoint(),
              manifest.sourceKey(),
              manifest.canonicalSha256(),
              sha256(CANONICAL.encodeCanonical(refJson).copyToByteArray())));
    }
    return List.copyOf(result);
  }

  /** Reopens the saved R or C publication; a public record alone is not a run. */
  private static OntologyRunInputs.PrerequisiteRun resolveScopedCatalogPrerequisite(
      Configuration configuration,
      OpenedStores stores,
      CanonicalModuleArtifactStore prerequisiteModules,
      AnalysisRunId id,
      ScopedPreparation foundation,
      UseTaskManifest manifest,
      AnalysisRunRequest request,
      FrozenConfiguration frozen,
      AnalysisRunOutput output,
      Set<String> priorTaskRefs) {
    var savedScope = request.ontologyInputs().scopeSelection();
    OntologyUseKind kind = savedScope.readingKind();
    if (kind != OntologyUseKind.REFERENCE && kind != OntologyUseKind.COMPUTATION && kind != null)
      throw invalid();
    if (output.ontologyOutput() == null
        || output.ontologyOutput().kind()
            != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || output.ontologyOutput().singleCheckpoint() != null
        || output.ontologyOutput().catalogCheckpoint() == null
        || !(output.ontologyOutput().catalogCheckpoint().address()
            instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || !id.equals(address.runId())
        || !output.ontologyOutput().sourceBasis().equals(foundation.sourceBasis())
        || !output
            .ontologyOutput()
            .evidencePublication()
            .equals(foundation.evidenceInput().step05Reference())
        || !output
            .ontologyOutput()
            .manifestFingerprint()
            .equals(request.ontologyInputs().manifestFingerprint())
        || !"CATALOG".equals(text(object(frozen.document(), "selectedScope"), "operation"))
        || !text(object(frozen.document(), "useExecution"), "useManifestSha256")
            .equals(manifest.canonicalSha256())
        || !OntologyRuntimeCodec.prerequisiteRunsToJson(savedScope.prerequisiteRuns())
            .equals(array(object(frozen.document(), "orchestration"), "prerequisiteRuns")))
      throw invalid();
    JsonNode savedKind =
        kind == null
            ? JsonNodeFactory.instance.nullNode()
            : JsonNodeFactory.instance.textNode(kind.name());
    if (!savedKind.equals(object(frozen.document(), "orchestration").get("readingKind")))
      throw invalid();
    var reader = new OntologyCheckpointReader(prerequisiteModules, stores.evidenceSteps(), refinementSourceReader(stores),
        scopedProjectionVerifier(stores.store(), configuration.journalDirectory()));
    var reference = output.ontologyOutput().catalogCheckpoint();
    org.sourceanalysis.app.analysis.knowledge.OntologyVerifiedScopedSelection verified;
    UseTaskManifest actualManifest;
    java.util.List<
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome>
        outcomes;
    if (kind == OntologyUseKind.REFERENCE) {
      var checkpoint = reader.reopenScopedCatalog(reference, foundation.sourceBasis());
      if (!reference.equals(checkpoint.checkpoint())
          || checkpoint.verifiedCheckpointReceipt() == null
          || !scopedPublicationProducer(frozen)
              .equals(checkpoint.verifiedCheckpointReceipt().moduleVersion())
          || !checkpoint.evidencePublication().equals(foundation.evidenceInput().step05Reference())
          || !checkpoint.prerequisiteRuns().equals(savedScope.prerequisiteRuns())) throw invalid();
      verified = checkpoint.verifiedScopedSelection();
      actualManifest = checkpoint.manifest();
      outcomes = checkpoint.publishedOutcomes();
    } else {
      if (!savedScope.prerequisiteRuns().isEmpty()) throw invalid();
      var checkpoint = reader.reopenScopedComputation(reference, foundation.sourceBasis());
      if (!reference.equals(checkpoint.checkpoint())
          || checkpoint.verifiedCheckpointReceipt() == null
          || !scopedPublicationProducer(frozen)
              .equals(checkpoint.verifiedCheckpointReceipt().moduleVersion())
          || !checkpoint.evidencePublication().equals(foundation.evidenceInput().step05Reference()))
        throw invalid();
      verified = checkpoint.verifiedScopedSelection();
      actualManifest = checkpoint.manifest();
      outcomes = checkpoint.publishedOutcomes();
    }
    OntologyUseKind stageKind =
        kind == OntologyUseKind.REFERENCE ? kind : OntologyUseKind.COMPUTATION;
    List<String> finalRefs = request.ontologyInputs().selectedTaskRefs().stream().sorted().toList();
    List<String> stage =
        finalRefs.stream().filter(ref -> manifest.task(ref).kind() == stageKind).toList();
    if (isAffectedVersion(frozen.kind())) stage = priorAffectedStage(frozen, finalRefs, manifest, stageKind);
    List<String> refs = outcomes.stream().map(value -> value.taskRef()).sorted().toList();
    if (verified == null
        || !verified.scopeReceiptSha256().equals(savedScope.receiptSha256())
        || !verified.finalTaskRefs().equals(finalRefs)
        || !verified.stageTaskRefs().equals(stage)
        || !java.util.Objects.equals(verified.readingKind(), kind)
        || !actualManifest.sourceKey().equals(manifest.sourceKey())
        || !actualManifest.canonicalSha256().equals(manifest.canonicalSha256())
        || !refs.equals(stage)
        || outcomes.stream().anyMatch(value -> value.kind() != stageKind)) throw invalid();
    for (String ref : refs) if (!priorTaskRefs.add(ref)) throw invalid();
    ArrayNode refJson = JsonNodeFactory.instance.arrayNode();
    refs.forEach(refJson::add);
    return new OntologyRunInputs.PrerequisiteRun(
        id,
        reference,
        manifest.sourceKey(),
        manifest.canonicalSha256(),
        sha256(CANONICAL.encodeCanonical(refJson).copyToByteArray()));
  }

  private static List<String> priorAffectedStage(
      FrozenConfiguration frozen, List<String> priorFinalRefs, UseTaskManifest manifest,
      OntologyUseKind expectedKind) {
    ObjectNode scope = object(object(frozen.document(), "orchestration"), "scope");
    List<String> affected = strictSortedStrings(array(scope, "affectedTaskRefs"));
    if (affected.isEmpty() || !priorFinalRefs.containsAll(affected)
        || affected.stream().anyMatch(ref -> manifest.task(ref).kind() != expectedKind))
      throw invalid();
    return affected;
  }

  /** The default private v8 path freezes the actual P02/P03 use graph before queuing a run. */
  private static Prepared prepareUseTaskReadings(
      Configuration configuration,
      OpenedStores stores,
      Target target,
      ModulePublicationReference firstRoundCheckpoint) {
    return prepareUseTaskReadings(configuration, stores, target, firstRoundCheckpoint, null);
  }

  /** Reopens v8 only through its saved tool and locator identities before any Node projection. */
  private static Prepared prepareUseTaskReadings(
      Configuration configuration,
      OpenedStores stores,
      Target target,
      ModulePublicationReference firstRoundCheckpoint,
      ObjectNode savedUseExecution) {
    Prepared foundation =
        prepareFoundation(configuration, stores, target, firstRoundCheckpoint, true);
    OntologyUseCheckpoint first = target == Target.CATALOG ? foundation.firstUseCheckpoint : null;
    FirstExecutionBinding firstExecution =
        target == Target.SINGLE
            ? null
            : firstExecutionBinding(stores, configuration, firstRoundCheckpoint, first);
    FrontendPreparation frontend = frontendPreparation(foundation.corpus(), savedUseExecution);
    OntologyEvidenceCorpus corpus =
        withFrontendDependencies(foundation.corpus(), frontend.dependencies());
    OntologyUseExecutionPreparation.Prepared usePrepared =
        target == Target.SINGLE
            ? OntologyUseExecutionPreparation.prepare(
                corpus, foundation.provisionalInputs().profile(), frontend.tool())
            : OntologyUseExecutionPreparation.prepare(
                corpus,
                foundation.provisionalInputs().profile(),
                frontend.tool(),
                first.manifest(),
                firstExecution.profileMatches());
    UseTaskManifest useManifest = usePrepared.manifest();
    if (!foundation
        .provisionalInputs()
        .manifestFingerprint()
        .equals(useManifest.oldManifestFingerprint())) {
      throw invalid();
    }

    List<String> oldSingles;
    if (target == Target.SINGLE) {
      oldSingles = new ArrayList<>(foundation.provisionalInputs().selectedTaskRefs());
    } else {
      if (!first.selection().oldPairTaskRefs().isEmpty()
          || !first.manifest().canonicalSha256().equals(useManifest.canonicalSha256())) {
        throw invalid();
      }
      oldSingles = first.selection().oldSingleTaskRefs();
    }
    List<UseTaskManifest.Task> expanded =
        useManifest.expandSelection(
            oldSingles,
            target == Target.SINGLE
                ? List.of()
                : foundation.provisionalInputs().selectedTaskRefs());
    ObjectNode executionBinding = providerExecutionIdentity(configuration).identity();
    ObjectNode firstExecutionIdentity =
        target == Target.SINGLE ? executionBinding : firstExecution.executionIdentity();
    OntologyUseExecutionContext useContext =
        new OntologyUseExecutionContext(
            corpus,
            usePrepared.materials(),
            useManifest,
            expanded,
            frontend.toolIdentity(),
            executionBinding,
            firstExecutionIdentity,
            first);
    ArtifactControls controls =
        useTaskOutputControls(configuration, stores, foundation.provisionalInputs(), frontend);
    ObjectNode frozen =
        freezeUseTaskConfiguration(
            configuration,
            foundation.provisionalInputs(),
            foundation.sourceBasis(),
            foundation.provisionalInputs().manifestFingerprint(),
            controls,
            useManifest,
            expanded,
            frontend,
            executionBinding,
            providerExecutionIdentity(configuration).realPath());
    return new Prepared(
        foundation.provisionalInputs(),
        foundation.sourceBasis(),
        corpus,
        controls,
        frozen,
        useContext,
        null,
        null);
  }

  private static OntologyEvidenceCorpus hydrateTechnicalSupport(
      ProgramGraphsReference navigation,
      AnalysisStepPublicationReference persistencePublication,
      SelectedSourceBasis basis,
      AnalysisStepPublicationReference sourcePublication,
      SourcePreparationReader sourceReader,
      OpenedStores stores,
      OntologyEvidenceCorpus corpus) {
    if (navigation == null && persistencePublication == null) {
      return corpus;
    }
    if (navigation == null || persistencePublication == null) {
      throw invalid();
    }

    AnalysisStepPublicationReference codePublication = navigation.publication();
    var code = new JavaCodeIndexReader(stores.technicalSteps()).reopen(navigation);
    var verified =
        new PreparedVerifiedSourceTextReader(
                sourceReader, new PreparedSourceArchive(stores.preparedArchive()))
            .reopen(new VerifiedSourceInventoryReference(sourcePublication));
    var navigationReceipt = stores.technicalSteps().reopen(codePublication).receipt();
    List<AnalysisStepPublicationReference> upstream =
        navigationReceipt.upstreamAnalysisStepReferences();
    if (upstream.size() < 2) {
      throw invalid();
    }
    JsonNode declared = corpus.provenance().path("upstream");
    if ("entry-evidence-index-v2".equals(
        corpus.provenance().path("entryDirectory").path("schemaVersion").asText())) {
      if (!JSON.valueToTree(new ApplicationDiscoveryReference(upstream.get(1)))
              .equals(declared.path("applicationDiscovery"))
          || !JSON.valueToTree(navigation).equals(declared.path("navigationPublication"))
          || !JSON.valueToTree(persistencePublication).equals(declared.path("persistencePublication"))) {
        throw invalid();
      }
    }
    var persistence =
        new PersistenceMaterialReader(stores.technicalSteps(), stores.sourceSteps())
            .reopenOntologyTechnicalSupport(
                persistencePublication,
                persistencePublication.address().runId(),
                new VerifiedSourceInventoryReference(sourcePublication),
                new ApplicationDiscoveryReference(upstream.get(1)),
                navigation,
                navigationReceipt.controls(),
                stores.technicalSteps().reopen(persistencePublication).receipt().controls(),
                basis.snapshotId().value());
    var callsByEntry =
        new LinkedHashMap<
            String, List<org.sourceanalysis.app.analysis.code.EntryCodeContext.CallSite>>();
    for (var entry : code.entries()) {
      if (entry.context() == null) continue;
      callsByEntry.put(
          entry.seed().entryId(),
          entry.context().calls().stream()
              .filter(call -> !call.actualArguments().isEmpty())
              .toList());
    }
    return corpus.withSourceSupport(
        new OntologySourceSupport(basis, code.catalog(), verified, persistence)
            .withSavedCallFacts(callsByEntry));
  }

  private static ModulePublicationReference reopenFirstRound(
      OpenedStores stores, AnalysisRunId runId) {
    var run = RunStoreBootstrap.reopenAnalysisRun(stores.store(), runId);
    if (run.lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED) {
      throw invalid();
    }
    AnalysisRunOutput output =
        RunStoreBootstrap.reopenAnalysisRunOutput(stores.store(), runId)
            .orElseThrow(OntologyConfiguredRuntime::invalid);
    if (output.ontologyOutput() == null
        || output.ontologyOutput().kind()
            != org.sourceanalysis.app.runtime.OntologyRunOutput.Kind.ONTOLOGY_SINGLE
        || output.ontologyOutput().singleCheckpoint() == null
        || !(output.ontologyOutput().singleCheckpoint().address()
            instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || !runId.equals(address.runId())) {
      throw invalid();
    }
    return output.ontologyOutput().singleCheckpoint();
  }

  private static void verifyFirstRound(
      org.sourceanalysis.app.analysis.knowledge.OntologySingleCheckpoint first,
      OntologyRunInputs inputs,
      OntologyTaskManifest manifest,
      String fingerprint) {
    if (!first.evidencePublication().equals(inputs.evidenceInput().step05Reference())
        || !first.sourceBasis().equals(inputs.evidenceInput().expectedSourceBasis())
        || !fingerprint.equals(sha256(first.manifest().canonicalJson().copyToByteArray()))
        || !Arrays.equals(
            first.manifest().canonicalJson().copyToByteArray(),
            manifest.canonicalJson().copyToByteArray())) {
      throw invalid();
    }
  }

  private static void verifyFirstUseRound(
      OntologyUseCheckpoint first,
      OntologyRunInputs inputs,
      OntologyTaskManifest manifest,
      String fingerprint) {
    if (!first.evidencePublication().equals(inputs.evidenceInput().step05Reference())
        || !first.sourceBasis().equals(inputs.evidenceInput().expectedSourceBasis())
        || !fingerprint.equals(first.manifest().oldManifestFingerprint())
        || !first.selection().oldPairTaskRefs().isEmpty()) {
      throw invalid();
    }
  }

  private static FrontendPreparation frontendPreparation(
      OntologyEvidenceCorpus corpus, ObjectNode savedUseExecution) {
    boolean required = hasFrontendBodies(corpus);
    ObjectNode savedLocator =
        savedUseExecution == null ? null : object(savedUseExecution, "frontendLocators");
    ObjectNode savedTool =
        savedUseExecution == null ? null : object(savedUseExecution, "frontendTool");
    ObjectNode locator = frontendLocator(savedLocator);
    List<OntologySourceSupport.FrontendDependency> dependencies = frontendDependencies(locator);
    if (!dependencies.isEmpty()) {
      OntologySourceSupport support =
          corpus.sourceSupport().orElseThrow(OntologyConfiguredRuntime::invalid);
      for (OntologySourceSupport.FrontendDependency dependency : dependencies) {
        if (!corpus.entries().containsKey(dependency.ownerEntryId())
            || !knownFrontendUnit(corpus, dependency.ownerEntryId(), dependency.triggerUnitId())) {
          throw invalid();
        }
        if (dependency.required()
            && support.fullFile(dependency.path(), dependency.sha256()).isEmpty()) {
          throw invalid();
        }
      }
    }
    if (!required) {
      if (savedTool != null && !"NOT_REQUIRED".equals(text(savedTool, "state"))) {
        throw invalid();
      }
      return new FrontendPreparation(null, dependencies, notRequired(), locator);
    }
    if (savedTool != null && !"PRESENT".equals(text(savedTool, "state"))) {
      throw invalid();
    }
    NodeToolPreparation node = nodeToolPreparation(savedTool);
    return new FrontendPreparation(node.tool(), dependencies, node.identity(), locator);
  }

  /** Reads the declared Node input and exact fixed helper files; it never starts the process. */
  private static NodeToolPreparation nodeToolPreparation(ObjectNode savedIdentity) {
    String configured = System.getenv("SOURCE_ANALYSIS_FRONTEND_NODE");
    if (configured == null || configured.isBlank()) {
      throw invalid();
    }
    Path declared = declaredAbsoluteFile(configured, false);
    Path executable = realRegularFile(declared, true);
    Path helperMain = realRegularFile(frontendHelperMain(), false);
    Path helperEntry = realRegularFile(helperMain.getParent().resolve("src/main.cjs"), false);
    Path packageJson = realRegularFile(helperMain.getParent().resolve("package.json"), false);
    Path packageLock = realRegularFile(helperMain.getParent().resolve("package-lock.json"), false);
    int timeoutMillis = 30_000;
    int maxStdoutBytes = 2 * 1024 * 1024;
    ObjectNode identity = JsonNodeFactory.instance.objectNode();
    identity.put("state", "PRESENT");
    identity.put("declaredNodeExecutable", declared.toString());
    identity.put("nodeExecutable", executable.toString());
    identity.put("nodeSha256", sha256(readBytes(executable)));
    identity.put("helperEntry", helperEntry.toString());
    identity.put("helperEntrySha256", sha256(readBytes(helperEntry)));
    identity.put("helperMain", helperMain.toString());
    identity.put("helperMainSha256", sha256(readBytes(helperMain)));
    identity.put("packageJsonSha256", sha256(readBytes(packageJson)));
    identity.put("packageLockSha256", sha256(readBytes(packageLock)));
    identity.put("timeoutMillis", timeoutMillis);
    identity.put("maxStdoutBytes", maxStdoutBytes);
    if (savedIdentity != null && !sameCanonical(savedIdentity, identity)) {
      throw invalid();
    }
    return new NodeToolPreparation(
        new NodeFrontendSyntaxTool(
            executable, helperEntry, Duration.ofMillis(timeoutMillis), maxStdoutBytes),
        identity);
  }

  private static OntologyEvidenceCorpus withFrontendDependencies(
      OntologyEvidenceCorpus corpus, List<OntologySourceSupport.FrontendDependency> dependencies) {
    if (dependencies.isEmpty()) return corpus;
    OntologySourceSupport support =
        corpus.sourceSupport().orElseThrow(OntologyConfiguredRuntime::invalid);
    return corpus.withSourceSupport(support.withFrontendDependencies(dependencies));
  }

  private static boolean hasFrontendBodies(OntologyEvidenceCorpus corpus) {
    for (JsonNode entry : corpus.entries().values()) {
      if (entry.path("frontend").path("units").isArray()
          && !entry.path("frontend").path("units").isEmpty()) return true;
    }
    return false;
  }

  private static boolean knownFrontendUnit(
      OntologyEvidenceCorpus corpus, String ownerEntryId, String triggerUnitId) {
    JsonNode units = corpus.entry(ownerEntryId).path("frontend").path("units");
    if (!units.isArray()) return false;
    for (JsonNode unit : units) {
      if (triggerUnitId.equals(unit.path("sourceUnitId").asText())) return true;
    }
    return false;
  }

  /** Reopens a saved locator only by re-reading its one fixed technical document. */
  private static ObjectNode frontendLocator(ObjectNode savedLocator) {
    if (savedLocator != null && "NOT_REQUIRED".equals(text(savedLocator, "state"))) {
      return savedLocator.deepCopy();
    }
    ObjectNode current = currentFrontendLocator();
    if (savedLocator != null && !sameCanonical(savedLocator, current)) {
      throw invalid();
    }
    return current;
  }

  private static ObjectNode currentFrontendLocator() {
    String configured = System.getenv("SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES");
    if (configured == null || configured.isBlank()) return notRequired();
    Path directory = declaredAbsoluteDirectory(configured);
    Path document = directory.resolve("frontend-dependencies.json");
    if (!Files.isRegularFile(document, LinkOption.NOFOLLOW_LINKS)
        || Files.isSymbolicLink(document)) {
      throw invalid();
    }
    byte[] bytes = readBytes(document);
    JsonNode decoded;
    try {
      decoded = JSON.readTree(bytes);
    } catch (IOException invalid) {
      throw invalid();
    }
    if (!(decoded instanceof ObjectNode root)) throw invalid();
    requireFields(root, Set.of("schemaVersion", "dependencies"));
    if (!"ontology-frontend-dependencies-v1".equals(text(root, "schemaVersion"))
        || !(root.get("dependencies") instanceof ArrayNode values)) throw invalid();
    List<OntologySourceSupport.FrontendDependency> dependencies = new ArrayList<>();
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode dependency)) throw invalid();
      requireFields(
          dependency,
          Set.of("ownerEntryId", "triggerUnitId", "path", "sha256", "role", "required"));
      if (!dependency.path("required").isBoolean()) throw invalid();
      dependencies.add(
          new OntologySourceSupport.FrontendDependency(
              text(dependency, "ownerEntryId"),
              text(dependency, "triggerUnitId"),
              text(dependency, "path"),
              text(dependency, "sha256"),
              text(dependency, "role"),
              dependency.path("required").booleanValue()));
    }
    dependencies.sort(
        (left, right) ->
            (left.ownerEntryId()
                    + '\u0000'
                    + left.triggerUnitId()
                    + '\u0000'
                    + left.path()
                    + '\u0000'
                    + left.sha256()
                    + '\u0000'
                    + left.role())
                .compareTo(
                    right.ownerEntryId()
                        + '\u0000'
                        + right.triggerUnitId()
                        + '\u0000'
                        + right.path()
                        + '\u0000'
                        + right.sha256()
                        + '\u0000'
                        + right.role()));
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("state", "PRESENT");
    result.put("directory", directory.toString());
    result.put("schemaVersion", "ontology-frontend-dependencies-v1");
    ArrayNode entries = result.putArray("entries");
    for (OntologySourceSupport.FrontendDependency dependency : dependencies) {
      ObjectNode item = entries.addObject();
      item.put("ownerEntryId", dependency.ownerEntryId());
      item.put("triggerUnitId", dependency.triggerUnitId());
      item.put("path", dependency.path());
      item.put("sha256", dependency.sha256());
      item.put("role", dependency.role());
      item.put("required", dependency.required());
    }
    result.put("fileSha256", sha256(bytes));
    result.put("canonicalSha256", sha256(CANONICAL.encodeCanonical(root).copyToByteArray()));
    return result;
  }

  private static List<OntologySourceSupport.FrontendDependency> frontendDependencies(
      ObjectNode locator) {
    if ("NOT_REQUIRED".equals(locator.path("state").asText())) return List.of();
    List<OntologySourceSupport.FrontendDependency> result = new ArrayList<>();
    for (JsonNode item : locator.withArray("entries")) {
      result.add(
          new OntologySourceSupport.FrontendDependency(
              text((ObjectNode) item, "ownerEntryId"),
              text((ObjectNode) item, "triggerUnitId"),
              text((ObjectNode) item, "path"),
              text((ObjectNode) item, "sha256"),
              text((ObjectNode) item, "role"),
              item.path("required").booleanValue()));
    }
    return List.copyOf(result);
  }

  private static Path frontendHelperMain() {
    return FrontendToolIdentity.frameworkHelperScript();
  }

  private static ObjectNode notRequired() {
    return JsonNodeFactory.instance.objectNode().put("state", "NOT_REQUIRED");
  }

  private static Path declaredAbsoluteDirectory(String configured) {
    try {
      Path value = Path.of(configured);
      if (!value.isAbsolute() || !value.normalize().equals(value)) throw invalid();
      if (!Files.isDirectory(value)) throw invalid();
      return value.toRealPath();
    } catch (IOException | SecurityException invalid) {
      throw invalid();
    }
  }

  private static Path declaredAbsoluteFile(String configured, boolean executable) {
    try {
      Path value = Path.of(configured);
      if (!value.isAbsolute()
          || !value.normalize().equals(value)
          || !Files.isRegularFile(value)
          || (executable && !Files.isExecutable(value))) throw invalid();
      return value;
    } catch (SecurityException invalid) {
      throw invalid();
    }
  }

  private static Path realRegularFile(Path value, boolean executable) {
    try {
      if (value == null
          || !Files.isRegularFile(value)
          || (executable && !Files.isExecutable(value))) throw invalid();
      Path real = value.toRealPath();
      if (!Files.isRegularFile(real, LinkOption.NOFOLLOW_LINKS)
          || (executable && !Files.isExecutable(real))) throw invalid();
      return real;
    } catch (IOException | SecurityException invalid) {
      throw invalid();
    }
  }

  private static byte[] readBytes(Path file) {
    try {
      return Files.readAllBytes(file);
    } catch (IOException | SecurityException invalid) {
      throw invalid();
    }
  }

  private static ProviderExecutionIdentity providerExecutionIdentity(Configuration configuration) {
    return providerExecutionIdentity(configuration, false);
  }

  private static ProviderExecutionIdentity providerExecutionIdentity(
      Configuration configuration, boolean normalRefinement) {
    return providerExecutionIdentity(configuration, normalRefinement, false);
  }

  private static ProviderExecutionIdentity providerExecutionIdentity(
      Configuration configuration, boolean normalRefinement, boolean fastScoped) {
    ModelJobProviderConfiguration provider = configuration.provider();
    if (provider.kind() != ModelProviderKind.CODEX_SUBSCRIPTION || provider.executable() == null) {
      throw invalid();
    }
    Path declared = declaredAbsoluteFile(provider.executable().toString(), true);
    Path real = realRegularFile(declared, true);
    ObjectNode identity = JsonNodeFactory.instance.objectNode();
    identity.put("providerBindingKey", PROVIDER_KEY);
    identity.put("quotaScope", provider.quotaScope());
    ObjectNode runtime = identity.putObject("runtimeIdentity");
    runtime.put("upstreamProvider", "codex_subscription");
    runtime.put("model", provider.model());
    runtime.put("reasoningEffort", provider.reasoningEffort());
    runtime.put("sandbox", "read-only");
    identity.put("launcherSha256", sha256(readBytes(real)));
    if (fastScoped) {
      identity.put("serviceTier", "fast");
    } else if (normalRefinement) {
      identity.put("serviceTier", "default");
    } else {
      identity.putNull("serviceTier");
    }
    return new ProviderExecutionIdentity(identity, real);
  }

  private static FirstExecutionBinding firstExecutionBinding(
      OpenedStores stores,
      Configuration configuration,
      ModulePublicationReference firstCheckpoint,
      OntologyUseCheckpoint firstCheckpointView) {
    if (firstCheckpointView == null || !firstCheckpoint.equals(firstCheckpointView.checkpoint())) {
      throw invalid();
    }
    if (!(firstCheckpoint.address()
        instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)) {
      throw invalid();
    }
    PersistedAnalysisRunRequest persisted =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(stores.store(), address.runId());
    if (persisted.request().requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || persisted.request().ontologyInputs().operation() != OntologyRunInputs.Operation.SINGLE
        || !persisted.request().selectedSourceBasis().equals(firstCheckpointView.sourceBasis())) {
      throw invalid();
    }
    FrozenConfiguration first;
    try {
      first =
          reopenFrozen(
              configuration, persisted.request().ontologyInputs().modelExecutionConfigurationRef());
    } catch (IOException invalid) {
      throw invalid();
    }
    if (first.kind() != FrozenConfigurationKind.USE_TASK_READING) throw invalid();
    ObjectNode use = object(first.document, "useExecution");
    if (!firstCheckpointView.manifest().canonicalSha256().equals(text(use, "useManifestSha256"))
        || !controlsNode(firstCheckpointView.controls())
            .equals(object(first.document, "outputControls"))) {
      throw invalid();
    }
    return new FirstExecutionBinding(
        object(use, "executionBinding"),
        sameCanonical(
            object(first.document, "profile"), object(configuration.ontology(), "profile")));
  }

  private static ArtifactControls useTaskOutputControls(
      Configuration configuration,
      OpenedStores stores,
      OntologyRunInputs inputs,
      FrontendPreparation frontend) {
    return useTaskOutputControls(configuration, stores, inputs, frontend, null, ReferenceReadingCapability.SCOPED_ENDPOINTS);
  }

  private static ArtifactControls useTaskOutputControls(
      Configuration configuration,
      OpenedStores stores,
      OntologyRunInputs inputs,
      FrontendPreparation frontend,
      List<OntologyUseKind> stageKinds,
      ReferenceReadingCapability referenceCapability) {
    List<byte[]> toolchainInputs = new ArrayList<>();
    toolchainInputs.add(
        inputs
            .evidenceInput()
            .expectedControls()
            .toolchainSha256()
            .value()
            .getBytes(StandardCharsets.UTF_8));
    toolchainInputs.add(CANONICAL.encodeCanonical(frontend.toolIdentity()).copyToByteArray());
    Sha256Digest toolchain = Sha256Digest.parse(framedSha256(toolchainInputs));
    Sha256Digest profile =
        Sha256Digest.parse(
            sha256(
                CANONICAL
                    .encodeCanonical(configuration.ontology().get("profile"))
                    .copyToByteArray()));
    Sha256Digest schema =
        resourceDigest(
            List.of(
                "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.class",
                "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySchemaFactory.class",
                "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseResponse.class"));
    List<byte[]> prompts = new ArrayList<>();
    for (String resource : scopedResourceKeys(stageKinds, referenceCapability)) {
      String path = resource.contains("/") ? resource : "use-first-v1/" + resource;
      prompts.add(resourceBytes("/prompts/evidence-ontology/" + path));
    }
    return new ArtifactControls(
        toolchain,
        profile,
        schema,
        Sha256Digest.parse(framedSha256(prompts)),
        stores.outputPolicies().reference());
  }

  private static List<String> scopedResourceKeys(List<OntologyUseKind> kinds) {
    return scopedResourceKeys(kinds, ReferenceReadingCapability.SCOPED_ENDPOINTS);
  }

  private static List<String> scopedResourceKeys(List<OntologyUseKind> kinds, ReferenceReadingCapability referenceCapability) {
    if (kinds == null
        || kinds.stream()
            .noneMatch(
                kind ->
                    kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING))
      return USE_PROMPT_RESOURCES;
    List<String> keys = new ArrayList<>();
    keys.add("use-first-v1/common.zh.txt");
    if (kinds.contains(OntologyUseKind.COMPUTATION)) {
      keys.add("use-first-v1/computation.zh.txt");
      keys.add("use-first-v1/output-contract.zh.txt");
    }
    if (kinds.contains(OntologyUseKind.REFERENCE)) {
      if (referenceCapability.corroborationPrompt() != null) {
        keys.add(referenceCapability.corroborationPrompt());
        keys.add("use-first-v3/output-contract.zh.txt");
      } else keys.add("use-first-v2/reference.zh.txt");
    }
    if (kinds.contains(OntologyUseKind.BUSINESS_BINDING))
      keys.add("use-first-v2/business-binding.zh.txt");
    if (referenceCapability.corroborationPrompt() == null || kinds.contains(OntologyUseKind.BUSINESS_BINDING))
      keys.add("use-first-v2/output-contract.zh.txt");
    return List.copyOf(keys);
  }

  private static ObjectNode useResourceDigests() {
    return useResourceDigests(null);
  }

  private static ObjectNode useResourceDigests(List<OntologyUseKind> kinds) {
    return useResourceDigests(kinds, ReferenceReadingCapability.SCOPED_ENDPOINTS);
  }

  private static ObjectNode useResourceDigests(List<OntologyUseKind> kinds, ReferenceReadingCapability referenceCapability) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    for (String resource : scopedResourceKeys(kinds, referenceCapability)) {
      String path = resource.contains("/") ? resource : "use-first-v1/" + resource;
      result.put(resource, sha256(resourceBytes("/prompts/evidence-ontology/" + path)));
    }
    result.put(
        "schemaBundleSha256",
        resourceDigest(
                List.of(
                    "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.class",
                    "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySchemaFactory.class",
                    "/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseResponse.class"))
            .value());
    return result;
  }

  private static byte[] resourceBytes(String name) {
    try (var stream = OntologyConfiguredRuntime.class.getResourceAsStream(name)) {
      if (stream == null) throw invalid();
      return stream.readAllBytes();
    } catch (IOException invalid) {
      throw invalid();
    }
  }

  private static String framedSha256(List<byte[]> values) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      for (byte[] value : values) {
        digest.update(java.nio.ByteBuffer.allocate(Long.BYTES).putLong(value.length).array());
        digest.update(value);
      }
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }

  private static void requireSelectedScope(
      OntologyTaskManifest manifest, Target target, Set<String> configured) {
    requireSelectedScope(manifest, target, configured, false);
  }

  private static void requireSelectedScope(
      OntologyTaskManifest manifest,
      Target target,
      Set<String> configured,
      boolean allowEmptySingle) {
    Set<String> available = new LinkedHashSet<>();
    if (target == Target.SINGLE) {
      manifest.singletons().forEach(task -> available.add(task.taskRef()));
    } else {
      manifest.pairs().forEach(task -> available.add(task.taskRef()));
    }
    if ((target == Target.SINGLE && configured.isEmpty() && !allowEmptySingle)
        || !available.containsAll(configured)) {
      throw invalid();
    }
  }

  private static Sha256Digest resourceDigest(List<String> resources) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      for (String name : resources) {
        try (var stream = OntologyConfiguredRuntime.class.getResourceAsStream(name)) {
          if (stream == null) throw invalid();
          byte[] bytes = stream.readAllBytes();
          digest.update(java.nio.ByteBuffer.allocate(Long.BYTES).putLong(bytes.length).array());
          digest.update(bytes);
        }
      }
      return Sha256Digest.parse(java.util.HexFormat.of().formatHex(digest.digest()));
    } catch (IOException | NoSuchAlgorithmException unavailable) {
      throw invalid();
    }
  }

  private static ModelJobExecutionConfiguration modelConfiguration(
      Configuration configuration,
      AnalysisRunId runId,
      OntologyProfile profile,
      ObjectNode expectedUseExecutionIdentity) {
    return modelConfiguration(
        configuration, runId, profile, expectedUseExecutionIdentity, false, false);
  }

  private static ModelJobExecutionConfiguration modelConfiguration(
      Configuration configuration,
      AnalysisRunId runId,
      OntologyProfile profile,
      ObjectNode expectedUseExecutionIdentity,
      boolean normalRefinement,
      boolean fastScoped) {
    ModelJobProviderConfiguration provider = configuration.provider();
    if (expectedUseExecutionIdentity != null
        && !expectedUseExecutionIdentity.equals(
            providerExecutionIdentity(configuration, normalRefinement, fastScoped).identity())) {
      throw invalid();
    }
    // Environment access and Codex command preflight occur only here, after the frozen-input
    // loader and manifest validation performed by PersistedOntologyRunExecutor.
    provider.validateExecutionEnvironment();
    if (provider.kind() != ModelProviderKind.CODEX_SUBSCRIPTION || provider.executable() == null) {
      throw invalid();
    }
    String home = System.getenv(provider.authentication().environmentNames().get(0));
    if (home == null || home.isBlank()) {
      throw invalid();
    }
    ModelRuntimeIdentityV1 identity =
        new ModelRuntimeIdentityV1(
            "codex_subscription", provider.model(), provider.reasoningEffort(), "read-only");
    StructuredModelProvider delegate =
        fastScoped
            ? CodexSubscriptionStructuredProvider.forFastProvidedMaterials(
                new CodexSubscriptionProfile(
                    provider.executable(),
                    Path.of(home),
                    provider.model(),
                    provider.reasoningEffort(),
                    provider.timeout()))
            : normalRefinement
                ? CodexSubscriptionStructuredProvider.forRefinementMaterials(
                    new CodexSubscriptionProfile(
                        provider.executable(),
                        Path.of(home),
                        provider.model(),
                        provider.reasoningEffort(),
                        provider.timeout()))
                : CodexSubscriptionStructuredProvider.forProvidedMaterials(
                    new CodexSubscriptionProfile(
                        provider.executable(),
                        Path.of(home),
                        provider.model(),
                        provider.reasoningEffort(),
                        provider.timeout()));
    ModelJobProviderBinding binding =
        expectedUseExecutionIdentity == null
            ? new ModelJobProviderBinding(
                PROVIDER_KEY,
                provider.quotaScope(),
                provider.maxConcurrentJobs(),
                List.of(delegate),
                identity,
                provider.capacity())
            : new ModelJobProviderBinding(
                PROVIDER_KEY,
                provider.quotaScope(),
                provider.maxConcurrentJobs(),
                List.of(delegate),
                identity,
                provider.capacity(),
                expectedUseExecutionIdentity);
    Map<String, List<String>> routing = new LinkedHashMap<>();
    for (String phase :
        List.of(
            "activity",
            "processGroup",
            "repositorySummary",
            "report",
            "ontologySingleEntry",
            "ontologyEntryPair")) {
      routing.put(phase, List.of(PROVIDER_KEY));
    }
    return new ModelJobExecutionConfiguration(
        configuration.maxConcurrentJobs(),
        Map.of(PROVIDER_KEY, binding),
        routing,
        configuration.journalDirectory(),
        runId,
        null,
        ActivityRetryProfile.defaults(),
        null,
        profile);
  }

  private static Path checkedDirectory(Path parent, String name) {
    try {
      Path child = parent.resolve(name);
      if (Files.exists(child, LinkOption.NOFOLLOW_LINKS)) {
        if (Files.isSymbolicLink(child) || !Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
          throw invalid();
        }
      } else {
        Files.createDirectory(child);
      }
      return child.toRealPath();
    } catch (IOException | SecurityException invalid) {
      throw invalid();
    }
  }

  private static ArtifactReference writeFrozen(Configuration configuration, ObjectNode frozen)
      throws IOException {
    byte[] bytes =
        isStreamedFrozen(frozen)
            ? canonicalFrozenBytes(frozen)
            : CANONICAL.encodeCanonical(frozen).copyToByteArray();
    ArtifactReference reference = referenceFor(bytes);
    Path directory = checkedDirectory(configuration.journalDirectory(), "ontology-configurations");
    Path target = directory.resolve(reference.sha256().value() + ".json");
    if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
      if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(target)
          || !Arrays.equals(Files.readAllBytes(target), bytes)) {
        throw invalid();
      }
      return reference;
    }
    try {
      Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    } catch (java.nio.file.FileAlreadyExistsException raced) {
      if (!Arrays.equals(Files.readAllBytes(target), bytes)) {
        throw invalid();
      }
    }
    return reference;
  }

  private static FrozenConfiguration reopenFrozen(
      Configuration configuration, ArtifactReference reference) throws IOException {
    return reopenFrozen(configuration.journalDirectory(), reference);
  }

  private static FrozenConfiguration reopenFrozen(
      Path journalDirectory, ArtifactReference reference) throws IOException {
    if (reference == null
        || !reference.artifactId().value().equals(FROZEN_PREFIX + reference.sha256().value())) {
      throw invalid();
    }
    Path directory = journalDirectory.resolve("ontology-configurations");
    Path file = directory.resolve(reference.sha256().value() + ".json");
    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(file)) {
      throw invalid();
    }
    byte[] bytes = Files.readAllBytes(file);
    if (!sha256(bytes).equals(reference.sha256().value())) {
      throw invalid();
    }
    JsonNode strictNode = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
    if (!(strictNode instanceof ObjectNode object)) {
      throw invalid();
    }
    String schema = text(object, "schemaVersion");
    if (OntologyCitationLifecycleContract.HISTORY_CONFIGURATION.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenCitationHistory(frozen, true);
      return new FrozenConfiguration(FrozenConfigurationKind.ADOPTED_CITATION_HISTORY_MIGRATION, frozen);
    }
    if (OntologyCitationLifecycleContract.LIVE_CONFIGURATION.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenLiveCitationReplacement(frozen, true);
      return new FrozenConfiguration(FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT, frozen);
    }
    if (ADOPTED_CITATION_HISTORY_MIGRATION_SCHEMA.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenAdoptedCitationHistoryMigration(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.ADOPTED_CITATION_HISTORY_MIGRATION,frozen);
    }
    if (Set.of(SOURCE_BOUND_FIRST_LAYER_VALIDATION_SCHEMA, OntologyUsePublicationContract.EXECUTION_CONFIGURATION).contains(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenSourceBoundFirstLayerValidation(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.SOURCE_BOUND_FIRST_LAYER_VALIDATION, frozen);
    }
    if (SCOPED_LIVE_CITATION_REPLACEMENT_SCHEMA.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenScopedLiveCitationReplacement(frozen); return new FrozenConfiguration(FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT, frozen);
    }
    if (SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenScopedLiveDependencyAndReview(frozen); return new FrozenConfiguration(FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW, frozen);
    }
    if (SCOPED_LIVE_REVIEW_SCHEMA.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenScopedLiveReview(frozen); return new FrozenConfiguration(FrozenConfigurationKind.SCOPED_LIVE_REVIEW, frozen);
    }
    if(SAVED_SCOPED_CORRECTIONS_SCHEMA.equals(schema)){
      JsonNode node=CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));if(!(node instanceof ObjectNode frozen))throw invalid();
      validateFrozenSavedScopedCorrections(frozen);return new FrozenConfiguration(FrozenConfigurationKind.SAVED_SCOPED_CORRECTIONS,frozen);
    }
    if (SAVED_SCOPED_RELATIONS_SCHEMA.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenSavedScopedRelations(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.SAVED_SCOPED_RELATIONS, frozen);
    }
    if (REVIEWED_COMPOSITIONS_SCHEMA.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenReviewedCompositions(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.REVIEWED_COMPOSITIONS, frozen);
    }
    if (SEPARATED_HANDOFF_OR_VIEW_SCHEMA.equals(schema) || LEGACY_REVIEWED_VIEW_ADOPTION_SCHEMA.equals(schema) || SEMANTIC_CURRENT_BUSINESS_VIEW_SCHEMA.equals(schema) || RESOLVED_SEMANTIC_BUSINESS_VIEW_SCHEMA.equals(schema) || PROTECTED_CORRESPONDENCE_BUSINESS_VIEW_SCHEMA.equals(schema) || INDEPENDENT_SOURCE_BUSINESS_VIEW_SCHEMA.equals(schema) || SCOPED_SOURCE_BUSINESS_VIEW_SCHEMA.equals(schema) || COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW_SCHEMA.equals(schema) || SCOPED_REFERENCE_BUSINESS_VIEW_SCHEMA.equals(schema) || COMPACT_BUSINESS_READINESS_SCHEMA.equals(schema) || CURRENT_RECORD_CORRECTION_SCHEMA.equals(schema)) {
      JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      if (CURRENT_RECORD_CORRECTION_SCHEMA.equals(schema)) {
        validateFrozenCurrentRecordCorrection(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.CURRENT_RECORD_CORRECTION, frozen);
      }
      if (COMPACT_BUSINESS_READINESS_SCHEMA.equals(schema)) {
        validateFrozenCompactBusinessReadiness(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.COMPACT_BUSINESS_READINESS, frozen);
      }
      if (SCOPED_REFERENCE_BUSINESS_VIEW_SCHEMA.equals(schema)) {
        validateFrozenScopedReferenceBusinessView(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.SCOPED_REFERENCE_BUSINESS_VIEW, frozen);
      }
      if (COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW_SCHEMA.equals(schema)) {
        validateFrozenCompatibleReviewedSourceBusinessView(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW, frozen);
      }
      if (SCOPED_SOURCE_BUSINESS_VIEW_SCHEMA.equals(schema)) {
        validateFrozenScopedSourceBusinessView(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.SCOPED_SOURCE_BUSINESS_VIEW, frozen);
      }
      if (INDEPENDENT_SOURCE_BUSINESS_VIEW_SCHEMA.equals(schema)) {
        validateFrozenIndependentSourceBusinessView(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.INDEPENDENT_SOURCE_BUSINESS_VIEW, frozen);
      }
      if (PROTECTED_CORRESPONDENCE_BUSINESS_VIEW_SCHEMA.equals(schema)) {
        validateFrozenProtectedCorrespondenceBusinessView(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.PROTECTED_CORRESPONDENCE_BUSINESS_VIEW, frozen);
      }
      if (RESOLVED_SEMANTIC_BUSINESS_VIEW_SCHEMA.equals(schema)) {
        validateFrozenResolvedSemanticBusinessView(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.RESOLVED_SEMANTIC_BUSINESS_VIEW, frozen);
      }
      if (SEMANTIC_CURRENT_BUSINESS_VIEW_SCHEMA.equals(schema)) {
        validateFrozenSemanticCurrentBusinessView(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.SEMANTIC_CURRENT_BUSINESS_VIEW, frozen);
      }
      if (LEGACY_REVIEWED_VIEW_ADOPTION_SCHEMA.equals(schema)) {
        validateFrozenLegacyReviewedViewAdoption(frozen);
        return new FrozenConfiguration(FrozenConfigurationKind.LEGACY_REVIEWED_VIEW_ADOPTION, frozen);
      }
      validateFrozenSeparatedHandoffOrView(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.SEPARATED_HANDOFF_OR_VIEW, frozen);
    }
    if (USE_TASK_READING_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) {
        throw invalid();
      }
      validateFrozenUseTaskReading(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.USE_TASK_READING, frozen);
    }
    if (SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenScopedUseOrBusinessView(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW, frozen);
    }
    if (PROJECTED_SCOPED_USE_READING_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenProjectedScopedUseReading(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.PROJECTED_SCOPED_USE_READING, frozen);
    }
    if (AFFECTED_SCOPED_TASK_READING_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenAffectedScopedTaskReading(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.AFFECTED_SCOPED_TASK_READING, frozen);
    }
    if (NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenNativeReferenceRecord(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION, frozen);
    }
    if (PROTECTED_TARGET_CORRECTION_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenProtectedTargetCorrection(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION, frozen);
    }
    if (NATIVE_RELATION_REPLACEMENT_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenNativeRelationReplacement(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT, frozen);
    }
    if (PROTECTED_SCOPED_CORRECTION_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenProtectedScopedCorrection(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION, frozen);
    }
    if (REVIEWED_SCOPED_BUSINESS_VIEW_SCHEMA.equals(schema)) {
      JsonNode node = parseCanonicalFrozen(bytes, strictNode);
      if (!(node instanceof ObjectNode frozen)) throw invalid();
      validateFrozenReviewedScopedBusinessView(frozen);
      return new FrozenConfiguration(FrozenConfigurationKind.REVIEWED_SCOPED_BUSINESS_VIEW, frozen);
    }
    JsonNode node = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
    if (!(node instanceof ObjectNode canonicalObject)) {
      throw invalid();
    }
    if (LEGACY_ENTITY_CATALOG_READING_SCHEMA.equals(schema)) {
      requireFields(canonicalObject, LEGACY_ENTITY_CATALOG_READING_FIELDS);
      return new FrozenConfiguration(FrozenConfigurationKind.LEGACY_ENTITY_CATALOG_READING, canonicalObject);
    }
    if (LEGACY_CATALOG_REFINEMENT_SCHEMA.equals(schema)) {
      validateFrozenLegacyCatalogRefinement(canonicalObject);
      return new FrozenConfiguration(FrozenConfigurationKind.LEGACY_CATALOG_REFINEMENT, canonicalObject);
    }
    if (REVIEWED_SUPPLEMENT_REFINEMENT_SCHEMA.equals(schema)) {
      validateFrozenReviewedSupplementRefinement(canonicalObject);
      return new FrozenConfiguration(FrozenConfigurationKind.REVIEWED_SUPPLEMENT_REFINEMENT, canonicalObject);
    }
    if (PROTECTED_RECORD_CORRECTION_SCHEMA.equals(schema)) {
      validateFrozenProtectedRecordCorrection(canonicalObject);
      return new FrozenConfiguration(FrozenConfigurationKind.PROTECTED_RECORD_CORRECTION, canonicalObject);
    }
    throw invalid();
  }

  private static ArtifactReference referenceFor(ObjectNode frozen) {
    String digest =
        isStreamedFrozen(frozen)
            ? sha256CanonicalFrozen(frozen)
            : sha256(CANONICAL.encodeCanonical(frozen).copyToByteArray());
    return frozenReference(digest);
  }

  private static ArtifactReference referenceFor(byte[] canonicalBytes) {
    return frozenReference(sha256(canonicalBytes));
  }

  private static ArtifactReference frozenReference(String digest) {
    return new ArtifactReference(
        ArtifactId.parse(FROZEN_PREFIX + digest), Sha256Digest.parse(digest));
  }

  /**
   * Canonicalizes the fixed private V8 and V12 transports without a whole-root StringBuilder.
   *
   * <p>This is deliberately not a general JSON writer. It delegates every ordinary value and every
   * complete task value to {@link CanonicalJsonCodec}, splitting only the V8 root/useExecution/
   * useManifest/tasks boundaries.
   */
  private static byte[] canonicalFrozenBytes(ObjectNode frozen) {
    CanonicalFrozenCountingOutputStream count = new CanonicalFrozenCountingOutputStream();
    try {
      writeCanonicalFrozen(frozen, count);
      int length = Math.toIntExact(count.length());
      byte[] result = new byte[length];
      CanonicalFrozenBufferOutputStream buffer = new CanonicalFrozenBufferOutputStream(result);
      writeCanonicalFrozen(frozen, buffer);
      return buffer.completed();
    } catch (ArithmeticException overflow) {
      throw invalid();
    }
  }

  /**
   * Parses strict JSON and proves that its original transport bytes are the fixed V8 canonical
   * form.
   */
  private static JsonNode parseCanonicalFrozen(byte[] raw) {
    return parseCanonicalFrozen(raw, CANONICAL.parseStrictJson(ImmutableBytes.copyOf(raw)));
  }

  private static JsonNode parseCanonicalFrozen(byte[] raw, JsonNode parsed) {
    if (!(parsed instanceof ObjectNode frozen)) {
      throw invalid();
    }
    CanonicalFrozenExactOutputStream matcher = new CanonicalFrozenExactOutputStream(raw);
    try {
      writeCanonicalFrozen(frozen, matcher);
    } catch (ArithmeticException overflow) {
      throw invalid();
    }
    if (!matcher.matches()) {
      throw invalid();
    }
    return parsed;
  }

  private static boolean isUseTaskConfiguration(ObjectNode frozen) {
    JsonNode schema = frozen == null ? null : frozen.get("schemaVersion");
    return schema != null && schema.isTextual() && USE_TASK_READING_SCHEMA.equals(schema.textValue());
  }

  private static boolean isStreamedFrozen(ObjectNode frozen) {
    JsonNode schema = frozen == null ? null : frozen.get("schemaVersion");
    return isUseTaskConfiguration(frozen)
        || (schema != null
            && schema.isTextual()
            && (SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA.equals(schema.textValue())
                || REVIEWED_SCOPED_BUSINESS_VIEW_SCHEMA.equals(schema.textValue())
                || NATIVE_RELATION_REPLACEMENT_SCHEMA.equals(schema.textValue())
                || PROTECTED_SCOPED_CORRECTION_SCHEMA.equals(schema.textValue())
                || AFFECTED_SCOPED_TASK_READING_SCHEMA.equals(schema.textValue())
                || NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA.equals(schema.textValue())
                || PROTECTED_TARGET_CORRECTION_SCHEMA.equals(schema.textValue())
                || SOURCE_BOUND_FIRST_LAYER_VALIDATION_SCHEMA.equals(schema.textValue())
                || OntologyUsePublicationContract.EXECUTION_CONFIGURATION.equals(schema.textValue())
                || PROJECTED_SCOPED_USE_READING_SCHEMA.equals(schema.textValue())));
  }

  private static String sha256CanonicalFrozen(ObjectNode frozen) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      writeCanonicalFrozen(frozen, new CanonicalFrozenDigestOutputStream(digest));
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }

  private static boolean sameCanonicalFrozen(ObjectNode first, ObjectNode second) {
    byte[] firstBytes = canonicalFrozenBytes(first);
    CanonicalFrozenExactOutputStream matcher = new CanonicalFrozenExactOutputStream(firstBytes);
    try {
      writeCanonicalFrozen(second, matcher);
    } catch (ArithmeticException overflow) {
      return false;
    }
    return matcher.matches();
  }

  private static void writeCanonicalFrozen(ObjectNode frozen, CanonicalFrozenOutputStream output) {
    writeCanonicalFrozenRoot(frozen, output);
  }

  private static void writeCanonicalFrozenRoot(
      ObjectNode frozen, CanonicalFrozenOutputStream output) {
    output.write('{');
    int index = 0;
    for (CanonicalFrozenField field : canonicalFrozenFields(frozen)) {
      writeCanonicalFrozenFieldPrefix(field, index++, output);
      if ("useExecution".equals(field.name()) && field.value() instanceof ObjectNode useExecution) {
        writeCanonicalFrozenUseExecution(useExecution, output);
      } else {
        writeCanonicalFrozenValue(field.value(), output);
      }
    }
    output.write('}');
  }

  private static void writeCanonicalFrozenUseExecution(
      ObjectNode useExecution, CanonicalFrozenOutputStream output) {
    output.write('{');
    int index = 0;
    for (CanonicalFrozenField field : canonicalFrozenFields(useExecution)) {
      writeCanonicalFrozenFieldPrefix(field, index++, output);
      if ("useManifest".equals(field.name()) && field.value() instanceof ObjectNode useManifest) {
        writeCanonicalFrozenUseManifest(useManifest, output);
      } else {
        writeCanonicalFrozenValue(field.value(), output);
      }
    }
    output.write('}');
  }

  private static void writeCanonicalFrozenUseManifest(
      ObjectNode useManifest, CanonicalFrozenOutputStream output) {
    output.write('{');
    int index = 0;
    for (CanonicalFrozenField field : canonicalFrozenFields(useManifest)) {
      writeCanonicalFrozenFieldPrefix(field, index++, output);
      if ("tasks".equals(field.name()) && field.value() instanceof ArrayNode tasks) {
        writeCanonicalFrozenTasks(tasks, output);
      } else {
        writeCanonicalFrozenValue(field.value(), output);
      }
    }
    output.write('}');
  }

  private static void writeCanonicalFrozenTasks(
      ArrayNode tasks, CanonicalFrozenOutputStream output) {
    output.write('[');
    for (int index = 0; index < tasks.size(); index++) {
      if (index > 0) {
        output.write(',');
      }
      writeCanonicalFrozenValue(tasks.get(index), output);
    }
    output.write(']');
  }

  private static void writeCanonicalFrozenFieldPrefix(
      CanonicalFrozenField field, int index, CanonicalFrozenOutputStream output) {
    if (index > 0) {
      output.write(',');
    }
    writeCanonicalFrozenValue(JsonNodeFactory.instance.textNode(field.name()), output);
    output.write(':');
  }

  private static void writeCanonicalFrozenValue(
      JsonNode value, CanonicalFrozenOutputStream output) {
    byte[] bytes = CANONICAL.encodeCanonical(value).copyToByteArray();
    output.write(bytes, 0, bytes.length);
  }

  private static List<CanonicalFrozenField> canonicalFrozenFields(ObjectNode object) {
    List<CanonicalFrozenField> fields = new ArrayList<>();
    object
        .fields()
        .forEachRemaining(
            field ->
                fields.add(
                    new CanonicalFrozenField(
                        field.getKey(),
                        field.getValue(),
                        field.getKey().getBytes(StandardCharsets.UTF_8))));
    fields.sort((first, second) -> Arrays.compareUnsigned(first.utf8Name(), second.utf8Name()));
    return fields;
  }

  private record CanonicalFrozenField(String name, JsonNode value, byte[] utf8Name) {}

  private abstract static class CanonicalFrozenOutputStream extends java.io.OutputStream {
    @Override
    public abstract void write(int value);

    @Override
    public abstract void write(byte[] bytes, int offset, int length);

    @Override
    public final void write(byte[] bytes) {
      write(bytes, 0, bytes.length);
    }
  }

  private static final class CanonicalFrozenCountingOutputStream
      extends CanonicalFrozenOutputStream {
    private long length;

    @Override
    public void write(int value) {
      length = Math.addExact(length, 1L);
    }

    @Override
    public void write(byte[] bytes, int offset, int byteCount) {
      length = Math.addExact(length, byteCount);
    }

    private long length() {
      return length;
    }
  }

  private static final class CanonicalFrozenBufferOutputStream extends CanonicalFrozenOutputStream {
    private final byte[] bytes;
    private int offset;

    private CanonicalFrozenBufferOutputStream(byte[] bytes) {
      this.bytes = bytes;
    }

    @Override
    public void write(int value) {
      if (offset >= bytes.length) {
        throw invalid();
      }
      bytes[offset++] = (byte) value;
    }

    @Override
    public void write(byte[] source, int sourceOffset, int byteCount) {
      if (byteCount > bytes.length - offset) {
        throw invalid();
      }
      System.arraycopy(source, sourceOffset, bytes, offset, byteCount);
      offset += byteCount;
    }

    private byte[] completed() {
      if (offset != bytes.length) {
        throw invalid();
      }
      return bytes;
    }
  }

  private static final class CanonicalFrozenDigestOutputStream extends CanonicalFrozenOutputStream {
    private final MessageDigest digest;

    private CanonicalFrozenDigestOutputStream(MessageDigest digest) {
      this.digest = digest;
    }

    @Override
    public void write(int value) {
      digest.update((byte) value);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) {
      digest.update(bytes, offset, length);
    }
  }

  private static final class CanonicalFrozenExactOutputStream extends CanonicalFrozenOutputStream {
    private final byte[] expected;
    private long offset;
    private boolean exact = true;

    private CanonicalFrozenExactOutputStream(byte[] expected) {
      this.expected = expected;
    }

    @Override
    public void write(int value) {
      if (offset >= expected.length || expected[(int) offset] != (byte) value) {
        exact = false;
      }
      offset = Math.addExact(offset, 1L);
    }

    @Override
    public void write(byte[] bytes, int sourceOffset, int length) {
      long nextOffset = Math.addExact(offset, length);
      if (exact) {
        if (nextOffset > expected.length
            || Arrays.mismatch(
                    expected,
                    (int) offset,
                    (int) nextOffset,
                    bytes,
                    sourceOffset,
                    sourceOffset + length)
                >= 0) {
          exact = false;
        }
      }
      offset = nextOffset;
    }

    private boolean matches() {
      return exact && offset == expected.length;
    }
  }

  private static void validateFrozenUseTaskReading(ObjectNode frozen) {
    requireFields(frozen, USE_TASK_READING_FIELDS);
    if (!USE_TASK_READING_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    validateUseTaskConfigurationContents(frozen);
  }

  private static UseTaskManifest validateUseTaskConfigurationContents(ObjectNode frozen) {
    object(frozen, "normalizedConfig");
    object(frozen, "profile");
    object(frozen, "sourceBasis");
    object(frozen, "upstreamRefs");
    object(frozen, "selectedScope");
    object(frozen, "manifest");
    object(frozen, "outputControls");
    ObjectNode settings = object(frozen, "modelSettings");
    requireFields(settings, USE_TASK_MODEL_SETTINGS_FIELDS);
    positiveInt(settings, "maxConcurrentJobs");
    object(settings, "provider");
    declaredAbsoluteFile(text(settings, "launcherRealPath"), true);
    ObjectNode use = object(frozen, "useExecution");
    requireFields(use, USE_TASK_EXECUTION_FIELDS);
    ObjectNode manifest = object(use, "useManifest");
    UseTaskManifest reopened = UseTaskManifest.reopen(manifest);
    if (!reopened.canonicalSha256().equals(text(use, "useManifestSha256"))
        || !reopened.materialFingerprint().equals(text(use, "materialFingerprint"))) {
      throw invalid();
    }
    ArrayNode expanded = array(use, "expandedTaskRefs");
    List<String> refs = strictSortedStrings(expanded);
    if (!sha256(CANONICAL.encodeCanonical(expanded).copyToByteArray())
        .equals(text(use, "expandedSelectionSha256"))) throw invalid();
    for (String ref : refs) reopened.task(ref);
    validateFrozenFrontendTool(object(use, "frontendTool"));
    validateFrozenFrontendLocators(object(use, "frontendLocators"));
    ObjectNode resources = object(use, "resourceDigests");
    List<OntologyUseKind> kinds = null;
    if (SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || PROJECTED_SCOPED_USE_READING_SCHEMA.equals(text(frozen, "schemaVersion"))
        || SOURCE_BOUND_FIRST_LAYER_VALIDATION_SCHEMA.equals(text(frozen, "schemaVersion"))
        || OntologyUsePublicationContract.EXECUTION_CONFIGURATION.equals(text(frozen, "schemaVersion"))
        || AFFECTED_SCOPED_TASK_READING_SCHEMA.equals(text(frozen, "schemaVersion"))) {
      ObjectNode selectedScope = object(frozen, "selectedScope");
      Target target =
          switch (text(selectedScope, "operation")) {
            case "SINGLE" -> Target.SINGLE;
            case "CATALOG" -> Target.CATALOG;
            default -> throw invalid();
          };
      ObjectNode orchestration = object(frozen, "orchestration");
      OntologyUseKind kind;
      try {
        kind =
            orchestration.path("readingKind").isNull()
                ? null
                : OntologyUseKind.valueOf(text(orchestration, "readingKind"));
      } catch (IllegalArgumentException malformed) {
        throw invalid();
      }
      kinds = scopedStageKinds(target, kind, refs.stream().map(reopened::task).toList());
    }
    String protocol = frozen.path("orchestration").path("modelProtocol").asText();
    ReferenceReadingCapability referenceCapability =
        AFFECTED_SCOPED_TASK_READING_SCHEMA.equals(text(frozen, "schemaVersion"))
            ? ReferenceReadingCapability.forScopedOrchestration(protocol)
            : ReferenceReadingCapability.SCOPED_ENDPOINTS;
    LinkedHashSet<String> expectedResources = new LinkedHashSet<>(scopedResourceKeys(kinds, referenceCapability));
    expectedResources.add("schemaBundleSha256");
    requireFields(resources, expectedResources);
    for (String field : expectedResources) requireHash(text(resources, field));
    validateExecutionBinding(object(use, "executionBinding"));
    return reopened;
  }

  private static void validateFrozenScopedUseOrBusinessView(ObjectNode frozen) {
    requireFields(frozen, SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    if (!SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    if (!frozen.get("refinementExecution").isNull()) {
      validateFrozenScopedRefinement(frozen, false);
      return;
    }
    validateFrozenScopedUse(frozen, false);
  }

  private static void validateFrozenProjectedScopedUseReading(ObjectNode frozen) {
    Set<String> expected = new LinkedHashSet<>(SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    expected.add("modelEvidenceProjection");
    requireFields(frozen, expected);
    if (!PROJECTED_SCOPED_USE_READING_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !frozen.path("refinementExecution").isNull()) throw invalid();
    ObjectNode rule = object(frozen, "modelEvidenceProjection");
    requireFields(rule, Set.of("ruleVersion"));
    if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1
        .equals(text(rule, "ruleVersion"))) throw invalid();
    validateFrozenScopedUse(frozen, false);
  }

  private static void validateFrozenSourceBoundFirstLayerValidation(ObjectNode frozen) {
    Set<String> expected = new LinkedHashSet<>(SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    expected.add("modelEvidenceProjection");
    expected.add("firstLayerRules");
    requireFields(frozen, expected);
    boolean semantic = OntologyUsePublicationContract.EXECUTION_CONFIGURATION.equals(text(frozen, "schemaVersion"));
    if ((!semantic && !SOURCE_BOUND_FIRST_LAYER_VALIDATION_SCHEMA.equals(text(frozen, "schemaVersion")))
        || semantic != OntologyUsePublicationContract.USER_CONFIGURATION.equals(
            object(frozen, "normalizedConfig").path("schemaVersion").asText())
        || !frozen.path("refinementExecution").isNull()) throw invalid();
    var namedPolicy = OntologyUsePublicationContract.policies(CANONICAL).reference();
    if (semantic && !object(object(frozen, "outputControls"), "artifactPolicyRegistryRef").equals(
        referenceNode(new ArtifactReference(namedPolicy.artifactId(), namedPolicy.sha256())))) throw invalid();
    ObjectNode projection = object(frozen, "modelEvidenceProjection");
    requireFields(projection, Set.of("ruleVersion"));
    if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(text(projection, "ruleVersion"))) throw invalid();
    ObjectNode rules = object(frozen, "firstLayerRules");
    requireFields(rules, Set.of("materialProjection", "validationPolicy"));
    if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_MATERIAL_V2.equals(text(rules, "materialProjection"))
        || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2.equals(text(rules, "validationPolicy"))) throw invalid();
    validateFrozenScopedUse(frozen, false);
  }

  private static void validateFrozenAffectedScopedTaskReading(ObjectNode frozen) {
    requireFields(frozen, SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    if (!AFFECTED_SCOPED_TASK_READING_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !frozen.get("refinementExecution").isNull()) throw invalid();
    validateFrozenScopedUse(frozen, true);
  }

  private static void validateFrozenScopedUse(ObjectNode frozen, boolean affectedVersion) {
    UseTaskManifest manifest = validateUseTaskConfigurationContents(frozen);
    ObjectNode use = object(frozen, "useExecution");
    ObjectNode manifestIdentity = object(frozen, "manifest");
    requireFields(manifestIdentity, Set.of("fingerprint", "profileFingerprint"));
    String oldFingerprint = text(manifestIdentity, "fingerprint");
    String profileFingerprint = text(manifestIdentity, "profileFingerprint");
    requireHash(oldFingerprint);
    requireHash(profileFingerprint);
    if (!oldFingerprint.equals(manifest.oldManifestFingerprint())
        || !profileFingerprint.equals(
            sha256(CANONICAL.encodeCanonical(object(frozen, "profile")).copyToByteArray()))
        || !object(frozen, "upstreamRefs").path("firstRoundCheckpoint").isNull()) throw invalid();
    ObjectNode orchestration = object(frozen, "orchestration");
    requireFields(
        orchestration,
        Set.of("scope", "readingKind", "prerequisiteRuns", "modelProtocol", "budget", "identity"));
    String lastRunId = null;
    for (JsonNode item : array(orchestration, "prerequisiteRuns")) {
      if (!(item instanceof ObjectNode prior)) throw invalid();
      requireFields(
          prior,
          Set.of("runId", "checkpoint", "sourceKey", "useManifestSha256", "outcomeTaskRefsSha256"));
      String runId = AnalysisRunId.parse(text(prior, "runId")).value();
      if (lastRunId != null && lastRunId.compareTo(runId) >= 0) throw invalid();
      lastRunId = runId;
      if (text(prior, "sourceKey").isBlank()) throw invalid();
      requireHash(text(prior, "useManifestSha256"));
      requireHash(text(prior, "outcomeTaskRefsSha256"));
      ModulePublicationReference checkpoint = moduleReference(object(prior, "checkpoint"));
      if (!(checkpoint.address()
              instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
          || !runId.equals(address.runId().value())) throw invalid();
    }
    JsonNode kindNode = orchestration.get("readingKind");
    OntologyUseKind kind;
    try {
      kind = kindNode.isNull() ? null : OntologyUseKind.valueOf(text(orchestration, "readingKind"));
    } catch (IllegalArgumentException malformed) {
      throw invalid();
    }
    ObjectNode scope = object(orchestration, "scope");
    requireFields(
        scope,
        affectedVersion
            ? Set.of("mode", "includeEntryIds", "explicitLegacyTaskRefs", "receipt",
                "selectedTaskRefsSha256", "affectedTaskRefs")
            : Set.of("mode", "includeEntryIds", "explicitLegacyTaskRefs", "receipt",
                "selectedTaskRefsSha256"));
    if (!"FRONTEND_REGISTERED".equals(text(scope, "mode"))) throw invalid();
    strictSortedStrings(array(scope, "includeEntryIds"));
    List<String> oldRefs = strictSortedStrings(array(scope, "explicitLegacyTaskRefs"));
    ObjectNode receipt = object(scope, "receipt");
    requireFields(
        receipt,
        Set.of(
            "schemaVersion",
            "sourceKey",
            "materialFingerprint",
            "sourceMapSha256",
            "manifestFingerprint",
            "pageEntryIds",
            "additionalEntryIds",
            "entryIds",
            "directTaskRefs",
            "dependencyAdditions",
            "taskRefs",
            "excludedTaskRefs",
            "gaps"));
    if (!"ontology-use-scope-selection-v1".equals(text(receipt, "schemaVersion"))
        || !manifest.sourceKey().equals(text(receipt, "sourceKey"))
        || !manifest.materialFingerprint().equals(text(receipt, "materialFingerprint"))
        || !manifest.fingerprint().equals(text(receipt, "manifestFingerprint"))
        || !array(receipt, "gaps").isEmpty()) throw invalid();
    requireHash(text(receipt, "sourceMapSha256"));
    String selectedHash = text(scope, "selectedTaskRefsSha256");
    requireHash(selectedHash);
    ArrayNode selected = array(object(frozen, "selectedScope"), "taskRefs");
    ObjectNode selectedScope = object(frozen, "selectedScope");
    requireFields(selectedScope, Set.of("operation", "taskRefs"));
    Target target =
        switch (text(selectedScope, "operation")) {
          case "SINGLE" -> Target.SINGLE;
          case "CATALOG" -> Target.CATALOG;
          default -> throw invalid();
        };
    List<String> selectedRefs = strictSortedStrings(selected);
    if (affectedVersion) {
      validateAffectedSelection(strictSortedStrings(array(scope, "affectedTaskRefs")),
          selectedRefs, manifest, target, kind);
    }
    List<OntologyUseKind> stageKinds =
        scopedStageKinds(target, kind, selectedRefs.stream().map(manifest::task).toList());
    if ((target == Target.SINGLE && !array(orchestration, "prerequisiteRuns").isEmpty())
        || (array(orchestration, "prerequisiteRuns").isEmpty()
            && stageKinds.stream()
                .anyMatch(
                    value ->
                        value == OntologyUseKind.REFERENCE
                            || value == OntologyUseKind.BUSINESS_BINDING))) throw invalid();
    List<String> directRefs = strictSortedStrings(array(receipt, "directTaskRefs"));
    if (!List.copyOf(scopedRefs(manifest, directRefs, List.of(), target))
            .equals(strictSortedStrings(array(receipt, "taskRefs")))
        || !List.copyOf(scopedRefs(manifest, directRefs, oldRefs, target)).equals(selectedRefs))
      throw invalid();
    Set<String> selectedSet = Set.copyOf(selectedRefs);
    if (selectedRefs.isEmpty()
        || selectedRefs.stream()
            .map(manifest::task)
            .anyMatch(task -> !selectedSet.containsAll(task.dependencyTaskRefs()))
        || !selected.equals(array(use, "expandedTaskRefs"))
        || !selectedHash.equals(sha256(CANONICAL.encodeCanonical(selected).copyToByteArray()))
        || !(text(orchestration, "modelProtocol").equals(
                scopedProtocol(target, kind, selectedRefs.stream().map(manifest::task).toList(),
                    affectedVersion ? strictSortedStrings(array(scope, "affectedTaskRefs")) : List.of()))
            || text(orchestration, "modelProtocol").equals(
                ReferenceReadingCapability.previouslyFrozenCorroborationProtocol(
                    scopedProtocol(target, kind, selectedRefs.stream().map(manifest::task).toList(),
                        affectedVersion ? strictSortedStrings(array(scope, "affectedTaskRefs")) : List.of()))))
        || !Set.of("fast", "default")
            .contains(text(object(use, "executionBinding"), "serviceTier"))) throw invalid();
    ObjectNode budget = object(orchestration, "budget");
    requireFields(
        budget,
        Set.of(
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "cohortMaxConcurrency"));
    int maxStarts = positiveInt(budget, "maxStarts");
    int effective = positiveInt(budget, "maxConcurrency");
    int ceiling = positiveInt(budget, "cohortMaxConcurrency");
    requireHash(text(budget, "cohortId"));
    requireHash(text(budget, "sourceBasisSha256"));
    List<String> entries = strictSortedStrings(array(budget, "completeGeneratedEntryIds"));
    if (entries.isEmpty()
        || !entries.equals(strictSortedStrings(array(receipt, "entryIds")))
        || !text(budget, "sourceBasisSha256")
            .equals(
                sha256(
                    CANONICAL
                        .encodeCanonical(
                            OntologyRuntimeCodec.encodeSelectedSourceBasis(
                                OntologyRuntimeCodec.decodeSelectedSourceBasis(
                                    object(frozen, "sourceBasis"))))
                        .copyToByteArray()))
        || effective > ceiling
        || ceiling > Math.min(8, maxStarts)
        || effective != positiveInt(object(frozen, "modelSettings"), "maxConcurrentJobs")
        || !text(budget, "quotaScope").equals(text(object(use, "executionBinding"), "quotaScope")))
      throw invalid();
    ObjectNode identity = object(orchestration, "identity");
    requireFields(
        identity,
        Set.of(
            "sourceKey",
            "materialFingerprint",
            "useManifestSha256",
            "scopeReceiptSha256",
            "executionBindingSha256"));
    for (String field :
        List.of(
            "materialFingerprint",
            "useManifestSha256",
            "scopeReceiptSha256",
            "executionBindingSha256")) {
      requireHash(text(identity, field));
    }
    if (!text(identity, "sourceKey").equals(manifest.sourceKey())
        || !text(identity, "materialFingerprint").equals(manifest.materialFingerprint())
        || !text(identity, "useManifestSha256").equals(text(use, "useManifestSha256"))
        || !text(identity, "scopeReceiptSha256")
            .equals(sha256(CANONICAL.encodeCanonical(receipt).copyToByteArray()))
        || !text(identity, "executionBindingSha256")
            .equals(
                sha256(
                    CANONICAL.encodeCanonical(object(use, "executionBinding")).copyToByteArray())))
      throw invalid();
  }

  private static void validateFrozenReviewedScopedBusinessView(ObjectNode frozen) {
    requireFields(frozen, SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    if (!REVIEWED_SCOPED_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || frozen.path("refinementExecution").isNull()) throw invalid();
    validateFrozenScopedRefinement(frozen, true);
  }

  private static void validateFrozenNativeRelationReplacement(ObjectNode frozen) {
    requireFields(frozen, SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    if (!NATIVE_RELATION_REPLACEMENT_SCHEMA.equals(text(frozen, "schemaVersion"))
        || frozen.path("refinementExecution").isNull()) throw invalid();
    validateFrozenScopedRefinement(frozen, false);
  }

  private static void validateFrozenProtectedScopedCorrection(ObjectNode frozen) {
    requireFields(frozen, SCOPED_USE_OR_BUSINESS_VIEW_FIELDS);
    if (!PROTECTED_SCOPED_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"))
        || frozen.path("refinementExecution").isNull()) throw invalid();
    validateFrozenScopedRefinement(frozen, false);
  }

  private static void validateFrozenScopedRefinement(ObjectNode frozen, boolean businessView) {
    if (!frozen.get("useExecution").isNull() || !frozen.get("orchestration").isNull())
      throw invalid();
    object(frozen, "normalizedConfig");
    ObjectNode profile = object(frozen, "profile");
    object(frozen, "sourceBasis");
    ObjectNode upstream = object(frozen, "upstreamRefs");
    requireFields(upstream, Set.of("baseCatalogCheckpoint", "firstRoundCheckpoint"));
    moduleReference(object(upstream, "baseCatalogCheckpoint"));
    if (!upstream.get("firstRoundCheckpoint").isNull()) throw invalid();
    ObjectNode selected = object(frozen, "selectedScope");
    requireFields(selected, Set.of("operation", "taskRefs"));
    if (!"CATALOG".equals(text(selected, "operation"))
        || strictSortedStrings(array(selected, "taskRefs")).isEmpty()) throw invalid();
    ObjectNode manifest = object(frozen, "manifest");
    requireFields(manifest, Set.of("fingerprint", "profileFingerprint"));
    requireHash(text(manifest, "fingerprint"));
    if (!sha256(CANONICAL.encodeCanonical(profile).copyToByteArray())
        .equals(text(manifest, "profileFingerprint"))) throw invalid();
    object(frozen, "outputControls");
    ObjectNode settings = object(frozen, "modelSettings");
    requireFields(settings, USE_TASK_MODEL_SETTINGS_FIELDS);
    positiveInt(settings, "maxConcurrentJobs");
    ObjectNode provider = object(settings, "provider");
    declaredAbsoluteFile(text(settings, "launcherRealPath"), true);
    ObjectNode execution = object(frozen, "refinementExecution");
    Set<String> executionFields =
        new java.util.HashSet<>(
            Set.of(
                "plan",
                "planSha256",
                "inputSha256",
                "baseOutputPolicy",
                "resourceDigests",
                "executionBinding",
                "reviewedSupplement",
                "verifiedScope"));
    if (businessView) executionFields.add("businessViewRecipeSha256");
    requireFields(execution, executionFields);
    ObjectNode plan = object(execution, "plan");
    validateRefinementPlanWire(plan);
    boolean v18 = PROTECTED_TARGET_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"));
    boolean protectedCorrection = v18 ? plan.path("protectedByTargetCorrection").isObject()
        : !plan.get("recordCorrectionPolicy").isNull();
    if ((businessView ? !isReviewedScopedBusinessViewPlan(plan)
            : v18 ? !PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(text(plan, "schemaVersion")) || !protectedCorrection
            : NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"))
                ? !isCanonicalRelationAdoptionPlan(plan)
            : PROTECTED_SCOPED_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"))
                ? !isProtectedScopedCorrectionPlan(plan)
            : NATIVE_RELATION_REPLACEMENT_SCHEMA.equals(text(frozen, "schemaVersion"))
                ? !isNativeRelationReplacementPlan(plan) : !isScopedBusinessViewPlan(plan))
        || !plan.get("privateImport").isNull()
        || !plan.get("historicalReplay").isNull()
        || !plan.get("reviewedSupplement").isNull()
        || (protectedCorrection && !array(plan, "tasks").isEmpty())
        || !execution.get("reviewedSupplement").isNull()
        || !((isCanonicalRelationAdoptionPlan(plan) || v18) ? moduleReference(object(plan, "baseCatalogCheckpoint"))
            : OntologyPublicationSupport.metadataModuleReference(object(plan, "baseCatalogCheckpoint")))
            .equals(moduleReference(object(upstream, "baseCatalogCheckpoint")))
        || !array(object(plan, "scope"), "taskRefs").equals(array(selected, "taskRefs"))
        || !sha256(CANONICAL.encodeCanonical(plan).copyToByteArray())
            .equals(text(execution, "planSha256"))) throw invalid();
    if (businessView
        && !text(object(plan, "businessViewRecipe"), "sha256")
            .equals(text(execution, "businessViewRecipeSha256"))) throw invalid();
    requireHash(text(execution, "inputSha256"));
    validateBaseOutputPolicy(object(execution, "baseOutputPolicy"));
    ObjectNode resources = object(execution, "resourceDigests");
    requireFields(
        resources, protectedCorrection ? V11_RESOURCE_DIGEST_FIELDS : REVIEWED_SUPPLEMENT_RESOURCE_DIGEST_FIELDS);
    if (!sha256(CANONICAL.encodeCanonical(provider).copyToByteArray())
        .equals(text(resources, "modelConfigurationSha256"))) throw invalid();
    requireHash(text(resources, "sourceMaterialSha256"));
    for (String field :
        List.of("privateImportSha256", "historicalReplaySha256", "reviewedSupplementSha256")) {
      if (!resources.get(field).isNull()) throw invalid();
    }
    for (String field : List.of("promptBundleSha256", "schemaBundleSha256")) {
      if (array(plan, "tasks").isEmpty() && !protectedCorrection) {
        if (!resources.path(field).isNull()) throw invalid();
      } else requireHash(text(resources, field));
    }
    if (protectedCorrection) {
      ObjectNode policy = object(plan, v18 ? "protectedByTargetCorrection" : "recordCorrectionPolicy");
      if (!text(policy, "sha256").equals(text(resources, "recordCorrectionPolicySha256"))) {
        throw invalid();
      }
    }
    ObjectNode binding = object(execution, "executionBinding");
    validateExecutionBinding(binding);
    if (!Set.of("fast", "default").contains(text(binding, "serviceTier"))) throw invalid();
    if (protectedCorrection && !v18 && !"default".equals(text(binding, "serviceTier"))) throw invalid();
    if (v18 && !"fast".equals(text(binding, "serviceTier"))) throw invalid();
    if ((isNativeRelationReplacementPlan(plan) || isProtectedScopedCorrectionPlan(plan))
        && !"fast".equals(text(binding, "serviceTier"))) throw invalid();
    ObjectNode scope = object(execution, "verifiedScope");
    requireFields(
        scope,
        Set.of(
            "receiptSha256",
            "finalTaskRefs",
            "stageTaskRefs",
            "readingKind",
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "cohortMaxConcurrency"));
    requireHash(text(scope, "receiptSha256"));
    List<String> finalRefs = strictSortedStrings(array(scope, "finalTaskRefs"));
    List<String> stageRefs = strictSortedStrings(array(scope, "stageTaskRefs"));
    int starts = positiveInt(scope, "maxStarts");
    int concurrency = positiveInt(scope, "maxConcurrency");
    int ceiling = positiveInt(scope, "cohortMaxConcurrency");
    requireHash(text(scope, "cohortId"));
    requireHash(text(scope, "sourceBasisSha256"));
    List<String> entries = strictSortedStrings(array(scope, "completeGeneratedEntryIds"));
    ObjectNode planBudget = object(plan, "budget");
    JsonNode kind = scope.get("readingKind");
    if (kind == null
        || (!kind.isNull()
            && (!kind.isTextual()
                || !Set.of("COMPUTATION", "REFERENCE", "BUSINESS_BINDING")
                    .contains(kind.textValue())))
        || !array(scope, "finalTaskRefs").equals(array(selected, "taskRefs"))
        || !finalRefs.containsAll(stageRefs)
        || entries.isEmpty()
        || !text(scope, "sourceBasisSha256")
            .equals(
                sha256(
                    CANONICAL
                        .encodeCanonical(
                            OntologyRuntimeCodec.encodeSelectedSourceBasis(
                                OntologyRuntimeCodec.decodeSelectedSourceBasis(
                                    object(frozen, "sourceBasis"))))
                        .copyToByteArray()))
        || concurrency > ceiling
        || ceiling != Math.min(8, starts)
        || concurrency != positiveInt(settings, "maxConcurrentJobs")
        || !text(scope, "quotaScope").equals(text(binding, "quotaScope"))
        || positiveInt(planBudget, "maxStarts") > starts
        || positiveInt(planBudget, "maxConcurrency") > ceiling) throw invalid();
  }

  private static void validateFrozenLegacyCatalogRefinement(ObjectNode frozen) {
    requireFields(frozen, LEGACY_CATALOG_REFINEMENT_FIELDS);
    if (!LEGACY_CATALOG_REFINEMENT_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    object(frozen, "normalizedConfig");
    object(frozen, "profile");
    object(frozen, "sourceBasis");
    ObjectNode upstream = object(frozen, "upstreamRefs");
    requireFields(upstream, Set.of("baseCatalogCheckpoint", "firstRoundCheckpoint"));
    moduleReference(object(upstream, "baseCatalogCheckpoint"));
    moduleReference(object(upstream, "firstRoundCheckpoint"));
    ObjectNode selectedScope = object(frozen, "selectedScope");
    requireFields(selectedScope, Set.of("operation", "taskRefs"));
    if (!"CATALOG".equals(text(selectedScope, "operation"))
        || strictSortedStrings(array(selectedScope, "taskRefs")).isEmpty()) throw invalid();
    ObjectNode manifest = object(frozen, "manifest");
    requireFields(manifest, Set.of("fingerprint", "profileFingerprint"));
    requireHash(text(manifest, "fingerprint"));
    requireHash(text(manifest, "profileFingerprint"));
    object(frozen, "outputControls");
    ObjectNode settings = object(frozen, "modelSettings");
    requireFields(settings, USE_TASK_MODEL_SETTINGS_FIELDS);
    positiveInt(settings, "maxConcurrentJobs");
    object(settings, "provider");
    declaredAbsoluteFile(text(settings, "launcherRealPath"), true);

    ObjectNode execution = object(frozen, "refinementExecution");
    requireFields(execution, LEGACY_REFINEMENT_EXECUTION_FIELDS);
    ObjectNode plan = object(execution, "plan");
    validateRefinementPlanWire(plan);
    if (!isLegacyRefinementPlan(plan)) throw invalid();
    if (!sha256(CANONICAL.encodeCanonical(plan).copyToByteArray())
        .equals(text(execution, "planSha256"))) throw invalid();
    requireHash(text(execution, "inputSha256"));
    validateBaseOutputPolicy(object(execution, "baseOutputPolicy"));
    ObjectNode resources = object(execution, "resourceDigests");
    requireFields(resources, LEGACY_REFINEMENT_RESOURCE_DIGEST_FIELDS);
    requireHash(text(resources, "modelConfigurationSha256"));
    requireHash(text(resources, "sourceMaterialSha256"));
    if (array(plan, "tasks").isEmpty()) {
      if (!resources.path("promptBundleSha256").isNull()
          || !resources.path("schemaBundleSha256").isNull()) {
        throw invalid();
      }
    } else {
      requireHash(text(resources, "promptBundleSha256"));
      requireHash(text(resources, "schemaBundleSha256"));
    }
    requireNullableHash(resources, "privateImportSha256");
    requireNullableHash(resources, "historicalReplaySha256");
    ObjectNode binding = object(execution, "executionBinding");
    validateExecutionBinding(binding);
    if (!"default".equals(text(binding, "serviceTier"))) throw invalid();
  }

  private static void validateFrozenReviewedSupplementRefinement(ObjectNode frozen) {
    validateFrozenRefinementEnvelope(frozen, REVIEWED_SUPPLEMENT_REFINEMENT_SCHEMA, false);
  }

  /** Shared frozen refinement validation with an explicit, closed plan-version expectation. */
  private static void validateFrozenRefinementEnvelope(
      ObjectNode frozen, String expectedSchema, boolean requiresCorrectionPolicy) {
    requireFields(frozen, REVIEWED_SUPPLEMENT_REFINEMENT_FIELDS);
    if (!expectedSchema.equals(text(frozen, "schemaVersion"))) throw invalid();
    object(frozen, "normalizedConfig");
    object(frozen, "profile");
    object(frozen, "sourceBasis");
    ObjectNode upstream = object(frozen, "upstreamRefs");
    requireFields(upstream, Set.of("baseCatalogCheckpoint", "firstRoundCheckpoint"));
    moduleReference(object(upstream, "baseCatalogCheckpoint"));
    moduleReference(object(upstream, "firstRoundCheckpoint"));
    ObjectNode selectedScope = object(frozen, "selectedScope");
    requireFields(selectedScope, Set.of("operation", "taskRefs"));
    if (!"CATALOG".equals(text(selectedScope, "operation"))
        || strictSortedStrings(array(selectedScope, "taskRefs")).isEmpty()) throw invalid();
    ObjectNode manifest = object(frozen, "manifest");
    requireFields(manifest, Set.of("fingerprint", "profileFingerprint"));
    requireHash(text(manifest, "fingerprint"));
    requireHash(text(manifest, "profileFingerprint"));
    object(frozen, "outputControls");
    ObjectNode settings = object(frozen, "modelSettings");
    requireFields(settings, USE_TASK_MODEL_SETTINGS_FIELDS);
    positiveInt(settings, "maxConcurrentJobs");
    object(settings, "provider");
    declaredAbsoluteFile(text(settings, "launcherRealPath"), true);

    ObjectNode execution = object(frozen, "refinementExecution");
    requireFields(execution, REVIEWED_SUPPLEMENT_EXECUTION_FIELDS);
    ObjectNode plan = object(execution, "plan");
    validateRefinementPlanWire(plan);
    if (requiresCorrectionPolicy ? !isProtectedRecordCorrectionPlan(plan) : !isReviewedSupplementRefinementPlan(plan)) {
      throw invalid();
    }
    if (!sha256(CANONICAL.encodeCanonical(plan).copyToByteArray())
        .equals(text(execution, "planSha256"))) throw invalid();
    requireHash(text(execution, "inputSha256"));
    validateBaseOutputPolicy(object(execution, "baseOutputPolicy"));
    ObjectNode resources = object(execution, "resourceDigests");
    requireFields(
        resources,
        requiresCorrectionPolicy ? V11_RESOURCE_DIGEST_FIELDS : REVIEWED_SUPPLEMENT_RESOURCE_DIGEST_FIELDS);
    requireHash(text(resources, "modelConfigurationSha256"));
    requireHash(text(resources, "sourceMaterialSha256"));
    boolean hasPreparedMaterial = !array(plan, "tasks").isEmpty() || requiresCorrectionPolicy;
    if (!hasPreparedMaterial) {
      if (!resources.path("promptBundleSha256").isNull()
          || !resources.path("schemaBundleSha256").isNull()) {
        throw invalid();
      }
    } else {
      requireHash(text(resources, "promptBundleSha256"));
      requireHash(text(resources, "schemaBundleSha256"));
    }
    requireNullableHash(resources, "privateImportSha256");
    requireNullableHash(resources, "historicalReplaySha256");
    validateFrozenReviewedSupplement(
        plan.get("reviewedSupplement"), execution.get("reviewedSupplement"), resources);
    if (requiresCorrectionPolicy) {
      JsonNode policy = plan.get("recordCorrectionPolicy");
      if (!(policy instanceof ObjectNode reference)) throw invalid();
      requireFields(reference, Set.of("path", "sha256"));
      String digest = text(reference, "sha256");
      requireHash(digest);
      if (!digest.equals(text(resources, "recordCorrectionPolicySha256"))) throw invalid();
    }
    ObjectNode binding = object(execution, "executionBinding");
    validateExecutionBinding(binding);
    if (!"default".equals(text(binding, "serviceTier"))) throw invalid();
  }

  /** V11 retains the V10 envelope while requiring the explicit record-correction plan wire. */
  private static void validateFrozenProtectedRecordCorrection(ObjectNode frozen) {
    validateFrozenRefinementEnvelope(frozen, PROTECTED_RECORD_CORRECTION_SCHEMA, true);
  }

  private static void validateFrozenReviewedSupplement(
      JsonNode planReference, JsonNode frozenSupplement, ObjectNode resources) {
    if (planReference == null) throw invalid();
    if (planReference.isNull()) {
      if (!resources.path("reviewedSupplementSha256").isNull()
          || (frozenSupplement != null && !frozenSupplement.isNull())) {
        throw invalid();
      }
      return;
    }
    if (!(planReference instanceof ObjectNode reference)) throw invalid();
    requireFields(reference, Set.of("path", "sha256"));
    requireHash(text(reference, "sha256"));
    requireHash(text(resources, "reviewedSupplementSha256"));
    if (!text(reference, "sha256").equals(text(resources, "reviewedSupplementSha256"))) {
      throw invalid();
    }
    if (!(frozenSupplement instanceof ObjectNode supplement)) throw invalid();
    requireFields(supplement, Set.of("sha256", "package"));
    String expected = text(reference, "sha256");
    if (!expected.equals(text(supplement, "sha256"))) throw invalid();
    ObjectNode packageWire = object(supplement, "package");
    if (!OntologyReviewedSupplement.VERSION.equals(text(packageWire, "schemaVersion"))
        || !expected.equals(sha256(CANONICAL.encodeCanonical(packageWire).copyToByteArray()))) {
      throw invalid();
    }
  }

  private static void validateRefinementPlanWire(ObjectNode plan) {
    String schema = text(plan, "schemaVersion");
    if (LEGACY_REFINEMENT_PLAN_SCHEMA.equals(schema)) {
      requireFields(plan, REFINEMENT_PLAN_V1_FIELDS);
    } else if (REVIEWED_SUPPLEMENT_REFINEMENT_PLAN_SCHEMA.equals(schema)) {
      requireFields(plan, REFINEMENT_PLAN_V2_FIELDS);
      validateNullableFileReference(plan.get("reviewedSupplement"));
    } else if (PROTECTED_RECORD_CORRECTION_PLAN_SCHEMA.equals(schema)
        || SCOPED_BUSINESS_VIEW_PLAN_SCHEMA.equals(schema)) {
      requireFields(plan, REFINEMENT_PLAN_V3_FIELDS);
      validateNullableFileReference(plan.get("reviewedSupplement"));
      validateNullableFileReference(plan.get("recordCorrectionPolicy"));
    } else if (NATIVE_RELATION_REPLACEMENT_PLAN_SCHEMA.equals(schema) || PROTECTED_SCOPED_CORRECTION_PLAN_SCHEMA.equals(schema)) {
      requireFields(plan, REFINEMENT_PLAN_V3_FIELDS);
      if (!plan.path("privateImport").isNull() || !plan.path("historicalReplay").isNull()
          || !plan.path("reviewedSupplement").isNull() || !plan.path("recordCorrectionPolicy").isNull()
          || array(plan, "tasks").isEmpty()) throw invalid();
    } else if (PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(schema)) {
      Set<String> fields = new LinkedHashSet<>(REFINEMENT_PLAN_V5_FIELDS);
      fields.add("protectedByTargetCorrection");
      fields.add("nativeRelationAdoptions");
      requireFields(plan, fields);
      for (String field : List.of("privateImport", "historicalReplay", "reviewedSupplement",
          "recordCorrectionPolicy", "businessViewRecipe")) {
        if (!plan.path(field).isNull()) throw invalid();
      }
      if (!array(plan, "tasks").isEmpty()) throw invalid();
      JsonNode protectedReference = plan.get("protectedByTargetCorrection");
      JsonNode adoptionReference = plan.get("nativeRelationAdoptions");
      if (protectedReference.isNull() == adoptionReference.isNull()) throw invalid();
      validateNullableFileReference(protectedReference);
      validateNullableFileReference(adoptionReference);
    } else if (CANONICAL_RELATION_ADOPTION_PLAN_SCHEMA.equals(schema)) {
      Set<String> fields = new LinkedHashSet<>(REFINEMENT_PLAN_V5_FIELDS);
      fields.add("nativeRelationAdoption");
      requireFields(plan, fields);
      for (String field : List.of("privateImport", "historicalReplay", "reviewedSupplement",
          "recordCorrectionPolicy", "businessViewRecipe")) {
        if (!plan.path(field).isNull()) throw invalid();
      }
      if (!array(plan, "tasks").isEmpty() || !(plan.get("nativeRelationAdoption") instanceof ObjectNode reference)) throw invalid();
      validateNullableFileReference(reference);
    } else if (REVIEWED_SCOPED_BUSINESS_VIEW_PLAN_SCHEMA.equals(schema)) {
      requireFields(plan, REFINEMENT_PLAN_V5_FIELDS);
      if (!plan.path("privateImport").isNull()
          || !plan.path("historicalReplay").isNull()
          || !plan.path("reviewedSupplement").isNull()
          || !plan.path("recordCorrectionPolicy").isNull()
          || plan.path("businessViewRecipe").isNull()
          || !array(plan, "tasks").isEmpty()) {
        throw invalid();
      }
      validateNullableFileReference(plan.get("businessViewRecipe"));
    } else {
      throw invalid();
    }
    text(plan, "planId");
    try {
      if (isCanonicalRelationAdoptionPlan(plan) || PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(schema)) moduleReference(object(plan, "baseCatalogCheckpoint"));
      else OntologyPublicationSupport.metadataModuleReference(object(plan, "baseCatalogCheckpoint"));
    } catch (IllegalArgumentException invalid) {
      throw invalid();
    }
    ObjectNode scope = object(plan, "scope");
    requireFields(scope, REFINEMENT_SCOPE_FIELDS);
    List<String> refs = strictSortedStrings(array(scope, "taskRefs"));
    if (refs.isEmpty()) throw invalid();
    requireHash(text(scope, "fingerprint"));
    ArrayNode canonicalRefs = JsonNodeFactory.instance.arrayNode();
    refs.forEach(canonicalRefs::add);
    if (!text(scope, "fingerprint")
        .equals(sha256(CANONICAL.encodeCanonical(canonicalRefs).copyToByteArray())))
      throw invalid();
    ObjectNode budget = object(plan, "budget");
    requireFields(budget, REFINEMENT_BUDGET_FIELDS);
    int starts = positiveInt(budget, "maxStarts");
    int concurrency = positiveInt(budget, "maxConcurrency");
    if (concurrency > starts) throw invalid();
    validateNullableFileReference(plan.get("privateImport"));
    validateNullableFileReference(plan.get("historicalReplay"));
    ArrayNode tasks = array(plan, "tasks");
    int physicalStarts = 0;
    Set<String> taskKeys = new LinkedHashSet<>();
    for (JsonNode task : tasks) {
      RefinementTaskPlan parsed =
          (isNativeRelationReplacementPlan(plan) || isProtectedScopedCorrectionPlan(plan))
              ? RefinementTaskPlan.fromScopedRelationTask(task)
              : isScopedBusinessViewPlan(plan)
              ? RefinementTaskPlan.fromScoped(task)
              : RefinementTaskPlan.from(task);
      if ((isScopedBusinessViewPlan(plan) || isNativeRelationReplacementPlan(plan) || isProtectedScopedCorrectionPlan(plan)) && !taskKeys.add(text(parsed.task(), "taskKey")))
        throw invalid();
      if (parsed.exactReuse() == null) {
        physicalStarts++;
      }
    }
    if (physicalStarts > starts) throw invalid();
  }

  private static boolean isLegacyRefinementPlan(ObjectNode plan) {
    return LEGACY_REFINEMENT_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static boolean isReviewedSupplementRefinementPlan(ObjectNode plan) {
    return REVIEWED_SUPPLEMENT_REFINEMENT_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static boolean isProtectedRecordCorrectionPlan(ObjectNode plan) {
    return PROTECTED_RECORD_CORRECTION_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static boolean isScopedBusinessViewPlan(ObjectNode plan) {
    return SCOPED_BUSINESS_VIEW_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static boolean isReviewedScopedBusinessViewPlan(ObjectNode plan) {
    return REVIEWED_SCOPED_BUSINESS_VIEW_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static boolean isNativeRelationReplacementPlan(ObjectNode plan) {
    return NATIVE_RELATION_REPLACEMENT_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static boolean isProtectedScopedCorrectionPlan(ObjectNode plan) {
    return PROTECTED_SCOPED_CORRECTION_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static boolean isCanonicalRelationAdoptionPlan(ObjectNode plan) {
    return CANONICAL_RELATION_ADOPTION_PLAN_SCHEMA.equals(text(plan, "schemaVersion"));
  }

  private static void validateNullableFileReference(JsonNode value) {
    if (value == null || value.isNull()) return;
    if (!(value instanceof ObjectNode reference)) throw invalid();
    requireFields(reference, Set.of("path", "sha256"));
    text(reference, "path");
    requireHash(text(reference, "sha256"));
  }

  private static void validateBaseOutputPolicy(ObjectNode policy) {
    requireFields(policy, BASE_OUTPUT_POLICY_FIELDS);
    String snapshot = text(policy, "snapshotFile");
    String hash = text(policy, "sha256");
    requireHash(hash);
    if (!(BASE_OUTPUT_POLICY_DIRECTORY + "/" + hash + ".json").equals(snapshot)) {
      throw invalid();
    }
    ObjectNode reference = object(policy, "artifactPolicyRegistryRef");
    requireFields(reference, Set.of("artifactId", "sha256"));
    ArtifactId.parse(text(reference, "artifactId"));
    requireHash(text(reference, "sha256"));
  }

  private static void requireNullableHash(ObjectNode object, String field) {
    JsonNode value = object.get(field);
    if (value == null
        || (!value.isNull()
            && (!value.isTextual() || !value.textValue().matches("[0-9a-f]{64}")))) {
      throw invalid();
    }
  }

  private static void validateFrozenFrontendTool(ObjectNode tool) {
    String state = text(tool, "state");
    if ("NOT_REQUIRED".equals(state)) {
      requireFields(tool, Set.of("state"));
      return;
    }
    if (!"PRESENT".equals(state)) throw invalid();
    requireFields(
        tool,
        Set.of(
            "state",
            "declaredNodeExecutable",
            "nodeExecutable",
            "nodeSha256",
            "helperEntry",
            "helperEntrySha256",
            "helperMain",
            "helperMainSha256",
            "packageJsonSha256",
            "packageLockSha256",
            "timeoutMillis",
            "maxStdoutBytes"));
    declaredAbsoluteFile(text(tool, "declaredNodeExecutable"), true);
    declaredAbsoluteFile(text(tool, "nodeExecutable"), true);
    declaredAbsoluteFile(text(tool, "helperEntry"), false);
    declaredAbsoluteFile(text(tool, "helperMain"), false);
    requireHash(text(tool, "nodeSha256"));
    requireHash(text(tool, "helperEntrySha256"));
    requireHash(text(tool, "helperMainSha256"));
    requireHash(text(tool, "packageJsonSha256"));
    requireHash(text(tool, "packageLockSha256"));
    positiveInt(tool, "timeoutMillis");
    positiveInt(tool, "maxStdoutBytes");
  }

  private static void validateFrozenFrontendLocators(ObjectNode locators) {
    String state = text(locators, "state");
    if ("NOT_REQUIRED".equals(state)) {
      requireFields(locators, Set.of("state"));
      return;
    }
    if (!"PRESENT".equals(state)) throw invalid();
    requireFields(
        locators,
        Set.of("state", "directory", "schemaVersion", "entries", "fileSha256", "canonicalSha256"));
    declaredAbsoluteDirectory(text(locators, "directory"));
    if (!"ontology-frontend-dependencies-v1".equals(text(locators, "schemaVersion"))) {
      throw invalid();
    }
    requireHash(text(locators, "fileSha256"));
    requireHash(text(locators, "canonicalSha256"));
    JsonNode values = locators.get("entries");
    if (!(values instanceof ArrayNode entries)) throw invalid();
    String prior = null;
    for (JsonNode value : entries) {
      if (!(value instanceof ObjectNode entry)) throw invalid();
      requireFields(
          entry, Set.of("ownerEntryId", "triggerUnitId", "path", "sha256", "role", "required"));
      if (!entry.path("required").isBoolean()) throw invalid();
      OntologySourceSupport.FrontendDependency parsed =
          new OntologySourceSupport.FrontendDependency(
              text(entry, "ownerEntryId"),
              text(entry, "triggerUnitId"),
              text(entry, "path"),
              text(entry, "sha256"),
              text(entry, "role"),
              entry.path("required").booleanValue());
      String key =
          parsed.ownerEntryId()
              + '\u0000'
              + parsed.triggerUnitId()
              + '\u0000'
              + parsed.path()
              + '\u0000'
              + parsed.sha256()
              + '\u0000'
              + parsed.role();
      if (prior != null && prior.compareTo(key) >= 0) throw invalid();
      prior = key;
    }
  }

  static void validateExecutionBinding(ObjectNode identity) {
    requireFields(
        identity,
        Set.of(
            "providerBindingKey",
            "quotaScope",
            "runtimeIdentity",
            "launcherSha256",
            "serviceTier"));
    text(identity, "providerBindingKey");
    text(identity, "quotaScope");
    requireHash(text(identity, "launcherSha256"));
    ObjectNode runtime = object(identity, "runtimeIdentity");
    requireFields(runtime, Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox"));
    for (String field : Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox")) {
      text(runtime, field);
    }
    JsonNode serviceTier = identity.get("serviceTier");
    if (!(serviceTier == null
        || serviceTier.isNull()
        || (serviceTier.isTextual() && !serviceTier.textValue().isBlank()))) throw invalid();
  }

  static List<String> strictSortedStrings(ArrayNode values) {
    List<String> result = new ArrayList<>();
    String prior = null;
    for (JsonNode value : values) {
      if (!value.isTextual()
          || value.textValue().isBlank()
          || (prior != null && prior.compareTo(value.textValue()) >= 0)) throw invalid();
      prior = value.textValue();
      result.add(prior);
    }
    return List.copyOf(result);
  }

  private static void requireHash(String value) {
    if (!value.matches("[0-9a-f]{64}")) throw invalid();
  }

  private static ObjectNode separatedBusinessFrozen(
      Configuration configuration, SeparatedBusinessPlan plan,
      PersistedAnalysisRunRequest source, ObjectNode sourceWire, ArtifactControls controls) {
    ObjectNode frozen = JsonNodeFactory.instance.objectNode();
    frozen.put("schemaVersion", separatedBusinessSchema(plan));
    frozen.set("normalizedConfig", configuration.document().deepCopy());
    frozen.set("profile", object(sourceWire, "ontologyInputs").get("profile").deepCopy());
    frozen.set("sourceBasis", sourceBasisNode(source.request().selectedSourceBasis()));
    frozen.set("outputControls", controlsNode(controls));
    ObjectNode execution = frozen.putObject("refinementExecution");
    execution.put("profile", plan.profile().name());
    execution.set("plan", plan.document());
    execution.put("planSha256", plan.sha256());
    if (plan.adoptionPlan() != null) {
      ObjectNode adoption = readSeparatedAdoptionPlan(plan.adoptionPlan());
      execution.set("adoptionPlan", adoption);
      execution.put("adoptionPlanSha256", plan.adoptionPlan().sha256());
      execution.put("adoptionPlanCanonicalSha256", sha256(CANONICAL.encodeCanonical(adoption).copyToByteArray()));
    }
    if (!usesPersistedSeparatedSource(plan)) execution.set("sourceRequest", sourceWire.deepCopy());
    var sourceRef = source.analysisRun().analysisRunRequestReference();
    execution.set("sourceRequestReference", referenceNode(
        new ArtifactReference(sourceRef.analysisRunRequestId(), sourceRef.sha256())));
    if (usesPersistedSeparatedSource(plan)) {
      execution.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()));
      execution.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()));
    } else if (plan.scopedReference()) {
      execution.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()));
    } else if (plan.profile() == SeparatedBusinessProfile.SEAL_SEMANTIC_HANDOFF) {
      execution.set("currentCheckpoint", OntologyPublicationSupport.metadataNode(plan.currentCheckpoint()));
    } else {
      execution.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()));
    }
    execution.putArray("tasks");
    execution.put("declarationState", "PENDING_AUTHENTICATION");
    execution.set("budgetSourceConfigurationRef",
        referenceNode(source.request().ontologyInputs().modelExecutionConfigurationRef()));
    ObjectNode resources = execution.putObject("resourceDigests");
    resources.put("schemaBundleSha256", controls.schemaBundleSha256().value());
    resources.put("toolchainSha256", controls.toolchainSha256().value());
    return frozen;
  }

  private static String separatedBusinessSchema(SeparatedBusinessPlan plan) {
    if (plan.usesSemanticCitationPublication())
      return plan.evidenceHistory() ? OntologyCitationLifecycleContract.HISTORY_CONFIGURATION
          : OntologyCitationLifecycleContract.LIVE_CONFIGURATION;
    if (plan.evidenceHistory()) return ADOPTED_CITATION_HISTORY_MIGRATION_SCHEMA;
    if (plan.scopedLive()) return plan.scopedLiveV3() ? SCOPED_LIVE_CITATION_REPLACEMENT_SCHEMA : plan.scopedLiveV2() ? SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA : SCOPED_LIVE_REVIEW_SCHEMA;
    if (plan.scopedRepairs()) return SAVED_SCOPED_CORRECTIONS_SCHEMA;
    if (plan.scopedRelations()) return SAVED_SCOPED_RELATIONS_SCHEMA;
    if (plan.reviewedCompositions()) return REVIEWED_COMPOSITIONS_SCHEMA;
    if (plan.currentRecordCorrection()) return CURRENT_RECORD_CORRECTION_SCHEMA;
    return plan.compactReadiness() ? COMPACT_BUSINESS_READINESS_SCHEMA : plan.scopedReference() ? SCOPED_REFERENCE_BUSINESS_VIEW_SCHEMA
        : plan.adoptionPlan() == null ? SEPARATED_HANDOFF_OR_VIEW_SCHEMA
        : "ontology-refinement-plan-v14".equals(plan.document().path("schemaVersion").asText()) ? COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW_SCHEMA
        : "ontology-refinement-plan-v13".equals(plan.document().path("schemaVersion").asText()) ? SCOPED_SOURCE_BUSINESS_VIEW_SCHEMA
        : "ontology-refinement-plan-v12".equals(plan.document().path("schemaVersion").asText()) ? INDEPENDENT_SOURCE_BUSINESS_VIEW_SCHEMA
        : PROTECTED_CORRESPONDENCE_BUSINESS_VIEW_SCHEMA;
  }

  private static boolean usesPersistedSeparatedSource(SeparatedBusinessPlan plan) {
    return plan.compactReadiness() || plan.currentRecordCorrection() || plan.reviewedCompositions() || plan.scopedRelations() || plan.scopedLive() || plan.evidenceHistory();
  }

  private static void validateFrozenLiveGoals(ObjectNode live, ObjectNode declaration, String snapshot) {
    ArrayNode expected = liveReadGoals(declaration, object(live, "selection"), object(live, "sourceProjection"),
        object(live, "providerIdentity"), snapshot), actual = array(live, "goals");
    if (expected.size() != actual.size()) throw invalid();
    ObjectNode origins = object(object(live, "selection"), "origins"), budget = object(live, "sharedBudget");
    for (int i = 0; i < expected.size(); i++) {
      ObjectNode goal = (ObjectNode) actual.get(i), base = (ObjectNode) expected.get(i);
      String stage = text(goal, "initialStage");
      if ("BLOCKED".equals(stage)) {
        base.put("initialStage", "BLOCKED").put("blockReason", text(goal, "blockReason"));
      } else if ("CORRECT".equals(stage) || ("READ".equals(stage) && goal.path("stableIdentity").isTextual())) {
        ObjectNode group = (ObjectNode) array(declaration, "scopes").get(i); String ref = null;
        if ("CORRECT".equals(stage)) ref = text(group, "correctionRecordRef");
        else for (JsonNode change : group.path("allowedChanges"))
          if (liveEditableChange((ObjectNode) change, Set.of("ontology-scoped-live-scope-v2", "ontology-scoped-live-scope-v3").contains(declaration.path("schemaVersion").asText()))) ref = change.path("recordRef").asText();
        if (ref == null || ref.isBlank()) throw invalid();
        base = "CORRECT".equals(stage)
            ? liveCorrectionGoal(base, object(origins, ref), text(budget, "sourceBasisSha256"), positiveInt(goal, "nextRound"))
            : liveWriteReadGoal(base, object(origins, ref), text(budget, "sourceBasisSha256"), positiveInt(goal, "nextRound"));
        ObjectNode anchor = object(goal, "originalAnchor"), account = object(goal, "historicalAccounting");
        requireFields(anchor, Set.of("sourceBasisSha256", "taskRef", "category", "path", "receiptSha256", "stableIdentity"));
        if (!text(budget, "sourceBasisSha256").equals(text(anchor, "sourceBasisSha256"))
            || !text(base, "stableIdentity").equals(text(anchor, "stableIdentity"))
            || !text(base, "stableIdentity").equals(text(account, "stableIdentity"))) throw invalid();
        base.set("originalAnchor", anchor.deepCopy()); base.set("historicalAccounting", account.deepCopy());
      } else if (!"READ".equals(stage)) throw invalid();
      if (!sameCanonical(base, goal)) throw invalid();
    }
  }

  private static void validateFrozenScopedLiveReview(ObjectNode frozen) {
    if (!SCOPED_LIVE_REVIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v22".equals(frozen.at("/refinementExecution/plan/schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static void validateFrozenScopedLiveDependencyAndReview(ObjectNode frozen) {
    if (!SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v23".equals(frozen.at("/refinementExecution/plan/schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static void validateFrozenAdoptedCitationHistoryMigration(ObjectNode frozen) {
    validateFrozenCitationHistory(frozen,
        OntologyCitationLifecycleContract.HISTORY_CONFIGURATION.equals(text(frozen, "schemaVersion")));
  }

  private static void validateFrozenCitationHistory(ObjectNode frozen, boolean semantic) {
    if (!(semantic ? OntologyCitationLifecycleContract.HISTORY_CONFIGURATION : ADOPTED_CITATION_HISTORY_MIGRATION_SCHEMA)
            .equals(text(frozen,"schemaVersion"))
        || !(semantic ? OntologyCitationLifecycleContract.HISTORY_PLAN : EVIDENCE_HISTORY_PLAN)
            .equals(frozen.at("/refinementExecution/plan/schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen,false);
    ObjectNode execution = object(frozen,"refinementExecution"), plan = object(execution,"plan");
    ObjectNode b = object(execution,"evidenceHistoryBinding");
    requireFields(b,Set.of("schemaVersion","recipeVersion","inputSha256","baseCatalogSha256","derivedViewSha256",
        "sourceProjectionSha256","readingsSha256","questionDispositionsSha256","evidenceSupersessionsSha256",
        "evidenceIndexSha256","currentQuestionDispositionsSha256","scopeObservationsSha256",
        "startAttempts","modelStarts","unknownStarts","executionTasks","baseViewCheckpoint","sourceBasis","scope"));
    if (!(semantic ? "ontology-citation-lifecycle-binding" : "ontology-scoped-relation-binding-v5")
            .equals(text(b,"schemaVersion"))
        || !(semantic ? OntologyCitationLifecycleContract.recipe(true)
            : org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.EVIDENCE_HISTORY_RECIPE)
            .equals(text(b,"recipeVersion"))
        || !b.path("baseViewCheckpoint").equals(plan.path("baseViewCheckpoint"))
        || !b.path("baseCatalogSha256").equals(plan.path("expectedBaseCatalogSha256"))
        || !execution.path("semanticHandoffCheckpoint").equals(plan.path("semanticHandoffCheckpoint"))
        || !array(b,"executionTasks").isEmpty()) throw invalid();
    for (String k : List.of("startAttempts","modelStarts","unknownStarts"))
      if (!b.path(k).isIntegralNumber() || !b.path(k).canConvertToInt() || b.path(k).intValue()!=0) throw invalid();
    for (String k : List.of("inputSha256","baseCatalogSha256","derivedViewSha256","sourceProjectionSha256",
        "readingsSha256","questionDispositionsSha256","evidenceSupersessionsSha256","evidenceIndexSha256",
        "currentQuestionDispositionsSha256","scopeObservationsSha256")) requireHash(text(b,k));
    object(b,"sourceBasis"); object(b,"scope");
  }

  private static void validateFrozenScopedLiveCitationReplacement(ObjectNode frozen) {
    validateFrozenLiveCitationReplacement(frozen,
        OntologyCitationLifecycleContract.LIVE_CONFIGURATION.equals(text(frozen, "schemaVersion")));
  }

  private static void validateFrozenLiveCitationReplacement(ObjectNode frozen, boolean semantic) {
    if (!(semantic ? OntologyCitationLifecycleContract.LIVE_CONFIGURATION : SCOPED_LIVE_CITATION_REPLACEMENT_SCHEMA)
            .equals(text(frozen, "schemaVersion"))
        || !(semantic ? OntologyCitationLifecycleContract.LIVE_PLAN : "ontology-refinement-plan-v24")
            .equals(frozen.at("/refinementExecution/plan/schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static void validateFrozenSavedScopedCorrections(ObjectNode frozen){
    if(!SAVED_SCOPED_CORRECTIONS_SCHEMA.equals(text(frozen,"schemaVersion"))||!"ontology-refinement-plan-v21".equals(frozen.at("/refinementExecution/plan/schemaVersion").asText()))throw invalid();
    validateSeparatedFrozen(frozen,false);
  }
  private static void validateScopedRepairBinding(ObjectNode frozen,ObjectNode execution,SeparatedBusinessPlan plan){
    ObjectNode input=object(execution,"scopedRelationInput"),b=object(execution,"scopedRelationBinding");
    requireFields(b,Set.of("schemaVersion","recipeVersion","inputSha256","baseCatalogSha256","derivedViewSha256","issuePlanSha256","reviewBundleSha256","sourceProjectionSha256","reviewJobs","baseViewCheckpoint","sourceBasis","scope","newModelStarts"));
    var declared=SeparatedFileDeclaration.parse(object(plan.document(),"scopedRelations"));
    if(!"ontology-scoped-relation-input-v3".equals(text(input,"schemaVersion"))||!"ontology-scoped-relation-binding-v2".equals(text(b,"schemaVersion"))||!"ontology-scoped-relation-recipe-v3".equals(text(b,"recipeVersion"))
        ||!declared.sha256().equals(text(b,"inputSha256"))||!declared.sha256().equals(sha256(CANONICAL.encodeCanonical(input).copyToByteArray()))
        ||!text(plan.document(),"expectedBaseCatalogSha256").equals(text(b,"baseCatalogSha256"))||!sameCanonical(object(b,"reviewJobs"),object(plan.document(),"expectedReviewJobs"))
        ||!sameCanonical(object(b,"baseViewCheckpoint"),OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()))
        ||!sameCanonical(object(execution,"semanticHandoffCheckpoint"),OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))
        ||!b.path("newModelStarts").isIntegralNumber()||b.path("newModelStarts").intValue()!=0
        ||!text(b,"sourceProjectionSha256").equals(sha256(CANONICAL.encodeCanonical(input.path("sourceUnits")).copyToByteArray())))throw invalid();
    for(String field:List.of("inputSha256","baseCatalogSha256","derivedViewSha256","issuePlanSha256","reviewBundleSha256","sourceProjectionSha256"))requireHash(text(b,field));
    SelectedSourceBasis basis=OntologyPublicationSupport.metadataValue(object(b,"sourceBasis"),SelectedSourceBasis.class);
    if(!sourceBasisNode(basis).equals(object(frozen,"sourceBasis")))throw invalid();
  }

  private static void validateFrozenSavedScopedRelations(ObjectNode frozen) {
    if (!SAVED_SCOPED_RELATIONS_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v20".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static void validateFrozenReviewedCompositions(ObjectNode frozen) {
    if (!REVIEWED_COMPOSITIONS_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v19".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static void validateFrozenSeparatedHandoffOrView(ObjectNode frozen) {
    if (!SEPARATED_HANDOFF_OR_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static void validateFrozenLegacyReviewedViewAdoption(ObjectNode frozen) {
    if (!LEGACY_REVIEWED_VIEW_ADOPTION_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    validateSeparatedFrozen(frozen, true);
  }

  private static void validateFrozenSemanticCurrentBusinessView(ObjectNode frozen) {
    if (!SEMANTIC_CURRENT_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    validateSeparatedFrozen(frozen, true);
  }

  private static void validateFrozenScopedReferenceBusinessView(ObjectNode frozen) {
    if (!SCOPED_REFERENCE_BUSINESS_VIEW_SCHEMA.equals(text(frozen,"schemaVersion"))
        || !"ontology-refinement-plan-v15".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen,false);
  }

  private static void validateFrozenCompactBusinessReadiness(ObjectNode frozen) {
    if (!COMPACT_BUSINESS_READINESS_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v16".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static void validateFrozenCurrentRecordCorrection(ObjectNode frozen) {
    if (!CURRENT_RECORD_CORRECTION_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v17".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, false);
  }

  private static ObjectNode compactReadinessBinding(
      org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadiness.Context context,
      SeparatedBusinessPlan plan) {
    ObjectNode binding = JsonNodeFactory.instance.objectNode();
    binding.put("recipeVersion", "ontology-current-business-view-recipe-v14");
    binding.put("inputRecipeVersion", context.recipeVersion());
    binding.put("inputCatalogSchema", "ontology-current-business-view-catalog-v2");
    binding.put("outputReportSchema", "ontology-business-readiness-assessment-v1");
    binding.put("sourceReportSchema", "ontology-semantic-correspondence-resolution-v7");
    binding.put("adoptionRuleVersion", context.adoptionPlan().path("ruleVersion").asText());
    binding.put("inputVerification", context.inputVerification());
    binding.set("sourceBasis", OntologyPublicationSupport.metadataNode(context.sourceBasis()));
    binding.set("scope", context.publishedScope());
    binding.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()));
    binding.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()));
    binding.put("currentDerivedViewSha256", sha256(CANONICAL.encodeCanonical(context.currentDerivedView()).copyToByteArray()));
    binding.put("adoptionPlanSha256", sha256(CANONICAL.encodeCanonical(context.adoptionPlan()).copyToByteArray()));
    return binding;
  }

  private static void validateFrozenCompatibleReviewedSourceBusinessView(ObjectNode frozen) {
    if (!COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v14".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, true);
  }

  private static void validateFrozenScopedSourceBusinessView(ObjectNode frozen) {
    if (!SCOPED_SOURCE_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v13".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, true);
  }

  private static void validateFrozenIndependentSourceBusinessView(ObjectNode frozen) {
    if (!INDEPENDENT_SOURCE_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v12".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, true);
  }

  private static void validateFrozenProtectedCorrespondenceBusinessView(ObjectNode frozen) {
    if (!PROTECTED_CORRESPONDENCE_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))
        || !"ontology-refinement-plan-v11".equals(frozen.path("refinementExecution").path("plan").path("schemaVersion").asText())) throw invalid();
    validateSeparatedFrozen(frozen, true);
  }

  private static void validateFrozenResolvedSemanticBusinessView(ObjectNode frozen) {
    if (!RESOLVED_SEMANTIC_BUSINESS_VIEW_SCHEMA.equals(text(frozen, "schemaVersion"))) throw invalid();
    validateSeparatedFrozen(frozen, true);
  }

  private static ObjectNode readSeparatedAdoptionPlan(SeparatedFileDeclaration declaration) {
    if (Files.isSymbolicLink(declaration.file())) throw invalid();
    Path real = realRegularFile(declaration.file(), false);
    byte[] bytes;
    try (var stream = Files.newInputStream(real, LinkOption.NOFOLLOW_LINKS)) {
      bytes = stream.readNBytes(SeparatedBusinessPlan.MAX_PLAN_BYTES + 1);
    } catch (IOException | SecurityException failure) {
      throw invalid();
    }
    if (bytes.length > SeparatedBusinessPlan.MAX_PLAN_BYTES
        || !declaration.sha256().equals(sha256(bytes))) throw invalid();
    JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
    if (!(parsed instanceof ObjectNode adoption)
        || !"ontology-current-view-adoption-plan-v1".equals(adoption.path("schemaVersion").asText()))
      throw invalid();
    return adoption;
  }

  private static void validateSeparatedFrozen(ObjectNode frozen, boolean adopted) {
    requireFields(frozen, Set.of("schemaVersion", "normalizedConfig", "profile", "sourceBasis",
        "outputControls", "refinementExecution"));
    ObjectNode normalized = object(frozen, "normalizedConfig");
    requireFields(normalized, ROOT_FIELDS);
    if (!CONFIG_SCHEMA.equals(text(normalized, "schemaVersion"))) throw invalid();
    requireFields(object(normalized, "paths"), PATH_FIELDS);
    requireFields(object(normalized, "policies"), POLICY_FIELDS);
    requireFields(object(normalized, "source"), SOURCE_FIELDS);
    requireFields(object(normalized, "ontology"), ONTOLOGY_FIELDS);
    requireFields(object(normalized, "modelJobs"), MODEL_JOB_FIELDS);
    ObjectNode execution = object(frozen, "refinementExecution");
    byte[] planBytes = CANONICAL.encodeCanonical(object(execution, "plan")).copyToByteArray();
    SeparatedBusinessPlan plan = SeparatedBusinessPlan.parse(null, planBytes);
    if (adopted != (plan.adoptionPlan() != null)) throw invalid();
    boolean seal = plan.profile() == SeparatedBusinessProfile.SEAL_SEMANTIC_HANDOFF;
    boolean current = plan.currentRecordCorrection();
    boolean composition = plan.reviewedCompositions();
    boolean scoped = plan.scopedRelations();
    String checkpointField = plan.scopedReference() || usesPersistedSeparatedSource(plan) ? "baseViewCheckpoint" : seal ? "currentCheckpoint" : "semanticHandoffCheckpoint";
    Set<String> executionFields = new LinkedHashSet<>(Set.of("profile", "plan", "planSha256",
        "sourceRequestReference", checkpointField, "tasks", "declarationState",
        "budgetSourceConfigurationRef", "resourceDigests"));
    if (!usesPersistedSeparatedSource(plan)) executionFields.add("sourceRequest");
    if (adopted) executionFields.addAll(Set.of("adoptionPlan", "adoptionPlanSha256", "adoptionPlanCanonicalSha256"));
    if (plan.scopedReference()) executionFields.addAll(Set.of("scopedReferenceEvidence","scopedReferenceEvidenceSha256"));
    if (plan.compactReadiness()) executionFields.addAll(Set.of("semanticHandoffCheckpoint", "compactBinding"));
    if (current) executionFields.addAll(Set.of("semanticHandoffCheckpoint", "currentBinding"));
    if (composition) executionFields.addAll(Set.of("semanticHandoffCheckpoint", "compositionInput", "compositionBinding"));
    if (scoped) executionFields.addAll(Set.of("semanticHandoffCheckpoint", "scopedRelationInput", "scopedRelationBinding"));
    if (plan.evidenceHistory()) executionFields.addAll(Set.of("semanticHandoffCheckpoint","evidenceHistoryBinding"));
    if (plan.scopedLive()) executionFields.addAll(Set.of("semanticHandoffCheckpoint", "livePreparation"));
    requireFields(execution, executionFields);
    if (plan.scopedLive()) {
      ObjectNode live = object(execution, "livePreparation");
      Set<String> liveFields = new LinkedHashSet<>(Set.of("scopeDeclaration", "selection", "sourceProjection", "providerIdentity", "sharedBudget", "goals", "scopeTaskRefs", "materialDigests", "budgetAccounting"));
      if (plan.scopedLiveV2()) liveFields.add("validationBudget");
      if (plan.scopedLiveV3()) liveFields.add("replacementWitnesses");
      requireFields(live, liveFields);
      if (plan.scopedLiveV2()) {
        ObjectNode validation = object(live, "validationBudget");
        requireFields(validation, Set.of("maxStarts", "previousStartAttempts", "remainingStarts", "ancestors"));
        JsonNode previous = validation.path("previousStartAttempts");
        if (!previous.isIntegralNumber() || !previous.canConvertToInt() || validation.path("maxStarts").asInt(-1) != 10
            || validation.path("remainingStarts").asInt(-1) != liveValidationRemaining(previous.intValue(), positiveInt(object(plan.document(), "readingBudget"), "maxNewStarts"))) throw invalid();
        array(validation, "ancestors");
      }
      ObjectNode declaration = object(live, "scopeDeclaration"); validateScopedLiveScope(declaration);
      if (!(plan.scopedLiveV3() ? "ontology-scoped-live-scope-v3" : plan.scopedLiveV2() ? "ontology-scoped-live-scope-v2" : "ontology-scoped-live-scope-v1")
          .equals(text(declaration, "schemaVersion"))) throw invalid();
      var declared = SeparatedFileDeclaration.parse(object(plan.document(), "scopedLiveScope"));
      if (!declared.sha256().equals(sha256(CANONICAL.encodeCanonical(declaration).copyToByteArray()))
          || !sameCanonical(object(execution, "semanticHandoffCheckpoint"), OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))) throw invalid();
      requireFields(object(live, "sharedBudget"), Set.of("cohortId", "sourceBasisSha256", "maxStarts", "maxConcurrency", "cohortMaxConcurrency", "quotaScope", "completeGeneratedEntryIds"));
      String snapshot = text(object(frozen, "sourceBasis"), "snapshotId");
      validateFrozenLiveGoals(live, declaration, snapshot);
      if (!sameCanonical(object(live, "materialDigests"), liveMaterialDigests(array(live, "goals")))) throw invalid();
    }
    if(scoped && plan.scopedRepairs())validateScopedRepairBinding(frozen,execution,plan);
    if (scoped && !plan.scopedRepairs()) {
      ObjectNode input = object(execution, "scopedRelationInput"), binding = object(execution, "scopedRelationBinding");
      requireFields(binding, Set.of("schemaVersion", "recipeVersion", "inputSha256", "baseCatalogSha256",
          "derivedViewSha256", "reviewSha256", "baseViewCheckpoint", "sourceBasis", "scope", "reviewAuthor", "newModelStarts"));
      var declared = SeparatedFileDeclaration.parse(object(plan.document(), "scopedRelations"));
      String scopedInputVersion = text(input, "schemaVersion");
      String scopedRecipeVersion = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.SCOPED_FULL_INPUT_VERSION.equals(scopedInputVersion)
          ? "ontology-scoped-relation-recipe-v2" : org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.SCOPED_RECIPE_VERSION;
      if (!Set.of(org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.SCOPED_INPUT_VERSION,
              org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.SCOPED_FULL_INPUT_VERSION).contains(scopedInputVersion)
          || !"ontology-scoped-relation-binding-v1".equals(text(binding, "schemaVersion"))
          || !scopedRecipeVersion.equals(text(binding, "recipeVersion"))
          || !declared.sha256().equals(text(binding, "inputSha256"))
          || !declared.sha256().equals(sha256(CANONICAL.encodeCanonical(input).copyToByteArray()))
          || !text(plan.document(), "expectedBaseCatalogSha256").equals(text(binding, "baseCatalogSha256"))
          || !text(plan.document(), "expectedReviewAuthor").equals(text(binding, "reviewAuthor"))
          || !sameCanonical(object(binding, "baseViewCheckpoint"), OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()))
          || !sameCanonical(object(execution, "semanticHandoffCheckpoint"), OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))
          || !binding.path("newModelStarts").isIntegralNumber() || binding.path("newModelStarts").intValue() != 0) throw invalid();
      for (String field : List.of("inputSha256", "baseCatalogSha256", "derivedViewSha256", "reviewSha256")) requireHash(text(binding, field));
      SelectedSourceBasis basis = OntologyPublicationSupport.metadataValue(object(binding, "sourceBasis"), SelectedSourceBasis.class);
      if (!sourceBasisNode(basis).equals(object(frozen, "sourceBasis"))) throw invalid();
    }
    if (composition) {
      ObjectNode input = object(execution, "compositionInput"), binding = object(execution, "compositionBinding");
      requireFields(binding, Set.of("schemaVersion", "recipeVersion", "inputSha256", "baseCatalogSha256",
          "derivedViewSha256", "reviewSha256", "baseViewCheckpoint", "sourceBasis", "scope", "reviewAuthor", "newModelStarts"));
      var declared = SeparatedFileDeclaration.parse(object(plan.document(), "reviewedCompositions"));
      if (!org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.INPUT_VERSION.equals(text(input, "schemaVersion"))
          || !"ontology-reviewed-composition-binding-v1".equals(text(binding, "schemaVersion"))
          || !org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.RECIPE_VERSION.equals(text(binding, "recipeVersion"))
          || !declared.sha256().equals(text(binding, "inputSha256"))
          || !declared.sha256().equals(sha256(CANONICAL.encodeCanonical(input).copyToByteArray()))
          || !text(plan.document(), "expectedBaseCatalogSha256").equals(text(binding, "baseCatalogSha256"))
          || !text(plan.document(), "expectedReviewAuthor").equals(text(binding, "reviewAuthor"))
          || !sameCanonical(object(binding, "baseViewCheckpoint"), OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()))
          || !sameCanonical(object(execution, "semanticHandoffCheckpoint"), OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))
          || !binding.path("newModelStarts").isIntegralNumber() || binding.path("newModelStarts").intValue() != 0) throw invalid();
      for (String field : List.of("inputSha256", "baseCatalogSha256", "derivedViewSha256", "reviewSha256")) requireHash(text(binding, field));
      SelectedSourceBasis basis = OntologyPublicationSupport.metadataValue(object(binding, "sourceBasis"), SelectedSourceBasis.class);
      if (!sourceBasisNode(basis).equals(object(frozen, "sourceBasis"))) throw invalid();
    }
    if (adopted) {
      ObjectNode adoption = object(execution, "adoptionPlan");
      if (!"ontology-current-view-adoption-plan-v1".equals(adoption.path("schemaVersion").asText())
          || !plan.adoptionPlan().sha256().equals(text(execution, "adoptionPlanSha256"))
          || !sha256(CANONICAL.encodeCanonical(adoption).copyToByteArray())
              .equals(text(execution, "adoptionPlanCanonicalSha256"))) throw invalid();
    }
    if (plan.scopedReference()) {
      ObjectNode evidence = object(execution,"scopedReferenceEvidence");
      boolean evidenceVersion = "ontology-scoped-reference-evidence-v1".equals(text(evidence,"schemaVersion"))
          ? Set.of("scoped-reference-rule-v1","scoped-reference-rule-v2").contains(text(evidence,"ruleVersion"))
          : "ontology-scoped-reference-evidence-v2".equals(text(evidence,"schemaVersion"))
              ? "scoped-reference-rule-v3".equals(text(evidence,"ruleVersion"))
              : "ontology-scoped-reference-evidence-v3".equals(text(evidence,"schemaVersion"))
                  && "scoped-reference-rule-v4".equals(text(evidence,"ruleVersion"));
      if (!evidenceVersion
          || !sameCanonical(object(evidence,"selection"),object(plan.document(),"selection"))
          || !sameCanonical(object(evidence,"baseViewCheckpoint"),OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()))
          || !sha256(CANONICAL.encodeCanonical(evidence).copyToByteArray()).equals(text(execution,"scopedReferenceEvidenceSha256"))) throw invalid();
    }
    if (plan.compactReadiness()) {
      ObjectNode binding = object(execution, "compactBinding");
      requireFields(binding, Set.of("recipeVersion", "inputRecipeVersion", "inputCatalogSchema", "outputReportSchema", "sourceReportSchema", "adoptionRuleVersion", "inputVerification", "sourceBasis", "scope", "semanticHandoffCheckpoint", "baseViewCheckpoint", "currentDerivedViewSha256", "adoptionPlanSha256"));
      if (!"ontology-current-business-view-recipe-v14".equals(text(binding, "recipeVersion"))
          || !"ontology-current-business-view-recipe-v13".equals(text(binding, "inputRecipeVersion"))
          || !"ontology-current-business-view-catalog-v2".equals(text(binding, "inputCatalogSchema"))
          || !"ontology-business-readiness-assessment-v1".equals(text(binding, "outputReportSchema"))
          || !"ontology-semantic-correspondence-resolution-v7".equals(text(binding, "sourceReportSchema"))
          || !"scoped-reference-rule-v4".equals(text(binding, "adoptionRuleVersion"))
          || !"PERSISTED_VERIFIED".equals(text(binding, "inputVerification"))
          || !sameCanonical(object(binding, "semanticHandoffCheckpoint"), OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))
          || !sameCanonical(object(binding, "baseViewCheckpoint"), OntologyPublicationSupport.metadataNode(plan.baseViewCheckpoint()))
          || !sameCanonical(object(execution, "semanticHandoffCheckpoint"), OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))) throw invalid();
      requireHash(text(binding, "currentDerivedViewSha256"));
      requireHash(text(binding, "adoptionPlanSha256"));
    }
    if (current) {
      ObjectNode binding = object(execution, "currentBinding");
      requireFields(binding, Set.of("schemaVersion", "mode", "stableIdentity", "policyFileSha256", "policySha256",
          "retainedNativeBeforeSha256", "currentEditBeforeSha256", "viewBeforeSha256", "projectionInputsSha256",
          "sourceTextsSha256", "materialSha256", "outputSchemaSha256", "sourceMapSha256",
          "systemInstructionsSha256", "presentedPromptSha256", "scope", "budget", "sharedBudget", "providerExecutionIdentity"));
      if (!"ontology-current-record-execution-binding-v1".equals(text(binding, "schemaVersion"))) throw invalid();
      ObjectNode selected = (ObjectNode) array(plan.document(), "currentRecordCorrections").get(0);
      String mode = selected.has("newRequest") ? "newRequest" : "adoptSavedPatch";
      if (!mode.equals(text(binding, "mode"))
          || !text(object(object(selected, mode), "policy"), "sha256").equals(text(binding, "policyFileSha256"))
          || !sameCanonical(object(execution, "semanticHandoffCheckpoint"), OntologyPublicationSupport.metadataNode(plan.semanticHandoffCheckpoint()))) throw invalid();
      for (String field : List.of("stableIdentity", "policyFileSha256", "policySha256", "retainedNativeBeforeSha256",
          "currentEditBeforeSha256", "viewBeforeSha256", "projectionInputsSha256", "sourceTextsSha256",
          "materialSha256", "outputSchemaSha256", "sourceMapSha256", "systemInstructionsSha256", "presentedPromptSha256"))
        requireHash(text(binding, field));
      if (!object(binding, "scope").has("taskRefs") || !object(binding, "budget").has("maxStarts")) throw invalid();
      if ("newRequest".equals(mode)) {
        object(binding, "sharedBudget"); object(binding, "providerExecutionIdentity");
      } else if (!binding.path("sharedBudget").isNull() || !binding.path("providerExecutionIdentity").isNull()) throw invalid();
    }
    ModulePublicationReference expectedCheckpoint = plan.inputCheckpoint();
    if (!plan.profile().name().equals(text(execution, "profile"))
        || !plan.sha256().equals(text(execution, "planSha256"))
        || !array(execution, "tasks").isEmpty()
        || !"PENDING_AUTHENTICATION".equals(text(execution, "declarationState"))
        || !expectedCheckpoint.equals(SeparatedBusinessPlan.checkpoint(object(execution, checkpointField)))) throw invalid();
    if (usesPersistedSeparatedSource(plan)) {
      ObjectNode sourceRef = object(execution, "sourceRequestReference");
      requireFields(sourceRef, Set.of("artifactId", "sha256"));
      if (!text(sourceRef, "artifactId").startsWith("run-request:")) throw invalid();
      requireHash(text(sourceRef, "artifactId").substring("run-request:".length()));
      requireHash(text(sourceRef, "sha256"));
      requireFields(object(execution, "budgetSourceConfigurationRef"), Set.of("artifactId", "sha256"));
      requireHash(text(object(execution, "budgetSourceConfigurationRef"), "sha256"));
      ObjectNode compactControls = object(frozen, "outputControls");
      ObjectNode compactResources = object(execution, "resourceDigests");
      validateCompactControls(compactControls, compactResources);
      return;
    }
    ObjectNode requestWire = object(execution, "sourceRequest");
    AnalysisRunRequest request = ONTOLOGY_CODEC.requestFromJson(requestWire);
    OntologyRunInputs inputs = request.ontologyInputs();
    if (inputs.operation() != OntologyRunInputs.Operation.CATALOG || inputs.scopeSelection() == null
        || inputs.firstRoundCheckpoint() != null
        || !object(frozen, "sourceBasis").equals(sourceBasisNode(request.selectedSourceBasis()))
        || !sameFrozenProfile(object(frozen, "profile"), inputs.profile())
        || !object(execution, "budgetSourceConfigurationRef").equals(referenceNode(inputs.modelExecutionConfigurationRef()))) throw invalid();
    byte[] requestBytes = CANONICAL.encodeCanonical(requestWire).copyToByteArray();
    ObjectNode requestRef = object(execution, "sourceRequestReference");
    requireFields(requestRef, Set.of("artifactId", "sha256"));
    if (!sha256(requestBytes).equals(text(requestRef, "sha256"))
        || !("run-request:" + framedSha256(List.of(
            "analysis-run-request-id-v7".getBytes(StandardCharsets.UTF_8), requestBytes)))
            .equals(text(requestRef, "artifactId"))) throw invalid();
    ObjectNode controls = object(frozen, "outputControls");
    requireFields(controls, Set.of("toolchainSha256", "profileSha256", "schemaBundleSha256",
        "promptBundleSha256", "artifactPolicyRegistryRef"));
    ObjectNode inheritedControls = controlsNode(inputs.evidenceInput().expectedControls());
    for (String field : List.of("toolchainSha256", "profileSha256", "schemaBundleSha256", "promptBundleSha256")) {
      if (!controls.get(field).equals(inheritedControls.get(field))) throw invalid();
    }
    ObjectNode registry = object(controls, "artifactPolicyRegistryRef");
    requireFields(registry, Set.of("artifactId", "sha256"));
    String registryId = text(registry, "artifactId");
    if (!registryId.startsWith("artifact-policy-registry:")) throw invalid();
    requireHash(registryId.substring("artifact-policy-registry:".length()));
    requireHash(text(registry, "sha256"));
    ObjectNode resources = object(execution, "resourceDigests");
    requireFields(resources, Set.of("schemaBundleSha256", "toolchainSha256"));
    for (String field : List.of("schemaBundleSha256", "toolchainSha256")) {
      if (!text(resources, field).equals(text(controls, field))) throw invalid();
    }
  }

  private static void validateCompactControls(ObjectNode controls, ObjectNode resources) {
    requireFields(controls, Set.of("toolchainSha256", "profileSha256", "schemaBundleSha256", "promptBundleSha256", "artifactPolicyRegistryRef"));
    requireFields(resources, Set.of("schemaBundleSha256", "toolchainSha256"));
    for (String field : List.of("schemaBundleSha256", "toolchainSha256", "profileSha256")) {
      requireHash(text(controls, field));
      if (resources.has(field) && !text(controls, field).equals(text(resources, field))) throw invalid();
    }
    if (!controls.path("promptBundleSha256").isNull()) requireHash(text(controls, "promptBundleSha256"));
    ObjectNode registry = object(controls, "artifactPolicyRegistryRef");
    requireFields(registry, Set.of("artifactId", "sha256"));
    String registryId = text(registry, "artifactId");
    if (!registryId.startsWith("artifact-policy-registry:")) throw invalid();
    requireHash(registryId.substring("artifact-policy-registry:".length()));
    requireHash(text(registry, "sha256"));
  }

  private static ObjectNode frozenDocument(
      Configuration configuration,
      OntologyRunInputs inputs,
      SelectedSourceBasis basis,
      String manifestFingerprint,
      ArtifactControls outputControls) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", LEGACY_ENTITY_CATALOG_READING_SCHEMA);
    result.set("normalizedConfig", configuration.document().deepCopy());
    result.set("profile", configuration.ontology().get("profile").deepCopy());
    result.set("sourceBasis", sourceBasisNode(basis));

    ObjectNode upstream = result.putObject("upstreamRefs");
    upstream.set("evidenceInput", configuration.ontology().get("evidenceInput").deepCopy());
    upstream.set(
        "preparedPublication", configuration.source().get("preparedPublication").deepCopy());
    upstream.set(
        "navigationPublication",
        nullableCopy(configuration.ontology().get("navigationPublication")));
    upstream.set(
        "persistencePublication",
        nullableCopy(configuration.ontology().get("persistencePublication")));
    if (inputs.firstRoundCheckpoint() == null) {
      upstream.putNull("firstRoundCheckpoint");
    } else {
      upstream.set("firstRoundCheckpoint", moduleNode(inputs.firstRoundCheckpoint()));
    }

    ObjectNode scope = result.putObject("selectedScope");
    scope.put("operation", inputs.operation().name());
    ArrayNode selected = scope.putArray("taskRefs");
    inputs.selectedTaskRefs().stream().sorted().forEach(selected::add);

    ObjectNode manifest = result.putObject("manifest");
    manifest.put("fingerprint", manifestFingerprint);
    manifest.put(
        "profileFingerprint",
        sha256(
            CANONICAL.encodeCanonical(configuration.ontology().get("profile")).copyToByteArray()));

    result.set("outputControls", controlsNode(outputControls));
    ObjectNode settings = result.putObject("modelSettings");
    settings.put("maxConcurrentJobs", configuration.maxConcurrentJobs());
    settings.set("provider", configuration.providerNode().deepCopy());
    return result;
  }

  private static ObjectNode freezeUseTaskConfiguration(
      Configuration configuration,
      OntologyRunInputs inputs,
      SelectedSourceBasis basis,
      String manifestFingerprint,
      ArtifactControls outputControls,
      UseTaskManifest useManifest,
      List<UseTaskManifest.Task> expanded,
      FrontendPreparation frontend,
      ObjectNode executionBinding,
      Path launcherRealPath) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", USE_TASK_READING_SCHEMA);
    result.set("normalizedConfig", configuration.document().deepCopy());
    result.set("profile", configuration.ontology().get("profile").deepCopy());
    result.set("sourceBasis", sourceBasisNode(basis));

    ObjectNode upstream = result.putObject("upstreamRefs");
    upstream.set("evidenceInput", configuration.ontology().get("evidenceInput").deepCopy());
    upstream.set(
        "preparedPublication", configuration.source().get("preparedPublication").deepCopy());
    upstream.set(
        "navigationPublication",
        nullableCopy(configuration.ontology().get("navigationPublication")));
    upstream.set(
        "persistencePublication",
        nullableCopy(configuration.ontology().get("persistencePublication")));
    if (inputs.firstRoundCheckpoint() == null) upstream.putNull("firstRoundCheckpoint");
    else upstream.set("firstRoundCheckpoint", moduleNode(inputs.firstRoundCheckpoint()));

    ObjectNode scope = result.putObject("selectedScope");
    scope.put("operation", inputs.operation().name());
    ArrayNode selected = scope.putArray("taskRefs");
    inputs.selectedTaskRefs().stream().sorted().forEach(selected::add);

    ObjectNode manifest = result.putObject("manifest");
    manifest.put("fingerprint", manifestFingerprint);
    manifest.put(
        "profileFingerprint",
        sha256(
            CANONICAL.encodeCanonical(configuration.ontology().get("profile")).copyToByteArray()));
    result.set("outputControls", controlsNode(outputControls));

    ObjectNode settings = result.putObject("modelSettings");
    settings.put("maxConcurrentJobs", configuration.maxConcurrentJobs());
    settings.set("provider", configuration.providerNode().deepCopy());
    settings.put("launcherRealPath", launcherRealPath.toString());

    ObjectNode use = result.putObject("useExecution");
    ObjectNode useManifestJson = useManifest.toJson();
    use.set("useManifest", useManifestJson);
    use.put("useManifestSha256", useManifest.canonicalSha256());
    use.put("materialFingerprint", useManifest.materialFingerprint());
    ArrayNode expandedRefs = use.putArray("expandedTaskRefs");
    expanded.stream().map(UseTaskManifest.Task::taskRef).sorted().forEach(expandedRefs::add);
    use.put(
        "expandedSelectionSha256",
        sha256(CANONICAL.encodeCanonical(expandedRefs).copyToByteArray()));
    use.set("frontendTool", frontend.toolIdentity());
    use.set("frontendLocators", frontend.locatorIdentity());
    use.set("resourceDigests", useResourceDigests());
    use.set("executionBinding", executionBinding.deepCopy());
    return result;
  }

  private static ObjectNode frozenRefinementDocument(
      Configuration configuration,
      OntologyRunInputs inputs,
      SelectedSourceBasis basis,
      ArtifactControls outputControls,
      RefinementPlan plan,
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> verifiedReads,
      OntologyReviewedSupplement reviewedSupplement,
      ObjectNode baseOutputPolicy,
      ObjectNode executionBinding,
      Path launcherRealPath) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put(
        "schemaVersion",
        plan.isLegacyRefinement() ? LEGACY_CATALOG_REFINEMENT_SCHEMA : plan.isReviewedSupplementRefinement() ? REVIEWED_SUPPLEMENT_REFINEMENT_SCHEMA : PROTECTED_RECORD_CORRECTION_SCHEMA);
    result.set("normalizedConfig", configuration.document().deepCopy());
    result.set("profile", configuration.ontology().get("profile").deepCopy());
    result.set("sourceBasis", sourceBasisNode(basis));

    ObjectNode upstream = result.putObject("upstreamRefs");
    upstream.set("baseCatalogCheckpoint", moduleNode(plan.baseCatalogCheckpoint()));
    if (inputs.firstRoundCheckpoint() == null) upstream.putNull("firstRoundCheckpoint");
    else upstream.set("firstRoundCheckpoint", moduleNode(inputs.firstRoundCheckpoint()));

    ObjectNode scope = result.putObject("selectedScope");
    scope.put("operation", "CATALOG");
    ArrayNode selected = scope.putArray("taskRefs");
    plan.scope().taskRefs().forEach(selected::add);

    ObjectNode manifest = result.putObject("manifest");
    manifest.put("fingerprint", inputs.manifestFingerprint());
    manifest.put(
        "profileFingerprint",
        sha256(
            CANONICAL.encodeCanonical(configuration.ontology().get("profile")).copyToByteArray()));
    result.set("outputControls", controlsNode(outputControls));

    ObjectNode settings = result.putObject("modelSettings");
    settings.put("maxConcurrentJobs", configuration.maxConcurrentJobs());
    settings.set("provider", configuration.providerNode().deepCopy());
    settings.put("launcherRealPath", launcherRealPath.toString());

    byte[] canonicalInput = CANONICAL.encodeCanonical(input.toJson()).copyToByteArray();
    byte[] canonicalPlan = CANONICAL.encodeCanonical(plan.document()).copyToByteArray();
    ObjectNode execution = result.putObject("refinementExecution");
    execution.set("plan", plan.document());
    execution.put("planSha256", plan.sha256());
    execution.put("inputSha256", sha256(canonicalInput));
    execution.set("baseOutputPolicy", baseOutputPolicy.deepCopy());
    ObjectNode resources = execution.putObject("resourceDigests");
    resources.put(
        "modelConfigurationSha256",
        sha256(CANONICAL.encodeCanonical(configuration.providerNode()).copyToByteArray()));
    resources.put("sourceMaterialSha256", sourceMaterialSha256(canonicalInput, canonicalPlan));
    if (verifiedReads.isEmpty()) {
      resources.putNull("promptBundleSha256");
      resources.putNull("schemaBundleSha256");
    } else {
      List<byte[]> prompts = new ArrayList<>();
      List<byte[]> schemas = new ArrayList<>();
      for (OntologyRefinementInput.PreparedRead prepared : verifiedReads) {
        prompts.add(
            ((plan.isScopedBusinessView() || PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(plan.document().path("schemaVersion").asText()))
                    ? prepared.request().presentedPrompt()
                    : prepared.request().systemInstructions())
                .getBytes(StandardCharsets.UTF_8));
        schemas.add(prepared.request().outputJsonSchema().copyToByteArray());
      }
      resources.put("promptBundleSha256", framedSha256(prompts));
      resources.put("schemaBundleSha256", framedSha256(schemas));
    }
    nullableHash(resources, "privateImportSha256", plan.privateImport());
    nullableHash(resources, "historicalReplaySha256", plan.historicalReplay());
    if (!plan.isLegacyRefinement()) {
      nullableHash(resources, "reviewedSupplementSha256", plan.reviewedSupplement());
      if (reviewedSupplement == null) {
        execution.putNull("reviewedSupplement");
      } else {
        ObjectNode frozenSupplement = execution.putObject("reviewedSupplement");
        frozenSupplement.put("sha256", plan.reviewedSupplement().sha256());
        frozenSupplement.set("package", reviewedSupplement.toJson());
      }
    }
    if (plan.isProtectedRecordCorrection() || (plan.isScopedBusinessView() && plan.recordCorrectionPolicy() != null)) {
      if (plan.recordCorrectionPolicy() == null) throw invalid();
      resources.put("recordCorrectionPolicySha256", plan.recordCorrectionPolicy().sha256());
    }
    if (PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(plan.document().path("schemaVersion").asText()))
      resources.put("recordCorrectionPolicySha256", text(object(plan.document(), "protectedByTargetCorrection"), "sha256"));
    execution.set("executionBinding", executionBinding.deepCopy());
    return result;
  }

  private static String sourceMaterialSha256(byte[] canonicalInput, byte[] canonicalPlan) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update("{\"input\":".getBytes(StandardCharsets.US_ASCII));
      digest.update(canonicalInput);
      digest.update(",\"plan\":".getBytes(StandardCharsets.US_ASCII));
      digest.update(canonicalPlan);
      digest.update((byte) '}');
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }

  private static void nullableHash(
      ObjectNode resources, String field, RefinementFileReference reference) {
    if (reference == null) {
      resources.putNull(field);
    } else {
      resources.put(field, reference.sha256());
    }
  }

  private static OntologyRunInputs decodeInputs(
      Configuration configuration,
      Target target,
      SelectedSourceBasis basis,
      ModulePublicationReference first,
      ArtifactReference modelReference) {
    return decodeInputs(configuration, target, basis, first, modelReference, null, null);
  }

  private static OntologyRunInputs decodeInputs(
      Configuration configuration,
      Target target,
      SelectedSourceBasis basis,
      ModulePublicationReference first,
      ArtifactReference modelReference,
      List<String> selectedRefs,
      OntologyRunInputs.ScopedSelection scopedSelection) {
    ObjectNode root = JsonNodeFactory.instance.objectNode();
    root.put(
        "schemaVersion",
        scopedSelection == null
            ? OntologyRuntimeCodec.REQUEST_SCHEMA
            : OntologyRuntimeCodec.SCOPED_REQUEST_SCHEMA);
    root.put("requestKind", AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS.name());
    ObjectNode inputs = root.putObject("ontologyInputs");
    inputs.put("operation", target == Target.SINGLE ? "SINGLE" : "CATALOG");
    inputs.set("evidenceInput", configuration.ontology().get("evidenceInput").deepCopy());
    inputs.set(
        "navigationPublication",
        nullableCopy(configuration.ontology().get("navigationPublication")));
    inputs.set(
        "persistencePublication",
        nullableCopy(configuration.ontology().get("persistencePublication")));
    inputs.set("profile", configuration.ontology().get("profile").deepCopy());
    inputs.put("manifestFingerprint", text(configuration.ontology(), "manifestFingerprint"));
    ArrayNode selected = inputs.putArray("selectedTaskRefs");
    (selectedRefs == null ? selectedTaskRefs(configuration.ontology(), target) : selectedRefs)
        .forEach(selected::add);
    if (scopedSelection != null) {
      ObjectNode scope = inputs.putObject("scopeSelection");
      scope.put("mode", scopedSelection.mode());
      scope.put("receiptSha256", scopedSelection.receiptSha256());
      if (scopedSelection.readingKind() == null) scope.putNull("readingKind");
      else scope.put("readingKind", scopedSelection.readingKind().name());
      scope.set(
          "prerequisiteRuns",
          OntologyRuntimeCodec.prerequisiteRunsToJson(scopedSelection.prerequisiteRuns()));
    }
    if (first == null) {
      inputs.putNull("firstRoundCheckpoint");
    } else {
      inputs.set("firstRoundCheckpoint", moduleNode(first));
    }
    inputs.set("modelExecutionConfigurationRef", referenceNode(modelReference));
    root.set("selectedSourceBasis", sourceBasisNode(basis));
    return ONTOLOGY_CODEC.requestFromJson(root).ontologyInputs();
  }

  private static List<String> selectedTaskRefs(ObjectNode ontology, Target target) {
    return selectedTaskRefs(ontology, target, false);
  }

  private static List<String> selectedTaskRefs(
      ObjectNode ontology, Target target, boolean allowEmptySingle) {
    String field = target == Target.SINGLE ? "selectedSingleTaskRefs" : "selectedPairTaskRefs";
    JsonNode node = ontology.get(field);
    if (!(node instanceof ArrayNode values)
        || (target == Target.SINGLE && values.isEmpty() && !allowEmptySingle)) {
      throw invalid();
    }
    List<String> result = new ArrayList<>();
    String prior = null;
    for (JsonNode value : values) {
      if (!value.isTextual()
          || value.textValue().isBlank()
          || (prior != null && prior.compareTo(value.textValue()) >= 0)) {
        throw invalid();
      }
      prior = value.textValue();
      result.add(prior);
    }
    return List.copyOf(result);
  }

  private static ArtifactReference placeholderModelReference() {
    return new ArtifactReference(
        ArtifactId.parse(FROZEN_PREFIX + "0".repeat(64)), Sha256Digest.parse("0".repeat(64)));
  }

  private static ObjectNode sourceBasisNode(SelectedSourceBasis basis) {
    if (basis == null || basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1) {
      throw invalid();
    }
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    node.put("kind", basis.kind().name());
    node.put("snapshotId", basis.snapshotId().value());
    node.put("effectiveScopeDigest", basis.effectiveScopeDigest().value());
    ObjectNode prepared = node.putObject("preparedSource");
    prepared.put("sourceVersionId", basis.preparedSource().sourceVersionId().value());
    prepared.set("publication", stepNode(basis.preparedSource().publication()));
    prepared.set("schemaBundleRef", referenceNode(basis.preparedSource().schemaBundleRef()));
    prepared.set(
        "artifactPolicyRegistryRef",
        referenceNode(
            new ArtifactReference(
                basis.preparedSource().artifactPolicyRegistryRef().artifactId(),
                basis.preparedSource().artifactPolicyRegistryRef().sha256())));
    node.putNull("legacyCapture");
    return node;
  }

  private static ObjectNode stepNode(AnalysisStepPublicationReference reference) {
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    ObjectNode address = node.putObject("address");
    address.put("runId", reference.address().runId().value());
    address.put("analysisStepKey", reference.address().analysisStepKey().wireValue());
    node.put("analysisStepArtifactRoot", reference.analysisStepArtifactRoot().value());
    node.put("analysisStepReceiptId", reference.analysisStepReceiptId().value());
    node.put("analysisStepReceiptSha256", reference.analysisStepReceiptSha256().value());
    return node;
  }

  private static AnalysisStepPublicationReference stepReference(ObjectNode node) {
    requireFields(
        node,
        Set.of(
            "address",
            "analysisStepArtifactRoot",
            "analysisStepReceiptId",
            "analysisStepReceiptSha256"));
    ObjectNode address = object(node, "address");
    requireFields(address, Set.of("runId", "analysisStepKey"));
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(
            AnalysisRunId.parse(text(address, "runId")),
            AnalysisStepKey.parse(text(address, "analysisStepKey"))),
        AnalysisStepArtifactRoot.parse(text(node, "analysisStepArtifactRoot")),
        AnalysisStepReceiptId.parse(text(node, "analysisStepReceiptId")),
        Sha256Digest.parse(text(node, "analysisStepReceiptSha256")));
  }

  private static ObjectNode moduleNode(ModulePublicationReference reference) {
    if (!(reference.address()
        instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)) {
      throw invalid();
    }
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    ObjectNode addressNode = node.putObject("address");
    addressNode.put("runId", address.runId().value());
    addressNode.put("analysisStepKey", address.analysisStepKey().wireValue());
    addressNode.put("moduleNumber", address.moduleNumber());
    addressNode.put("moduleKey", address.moduleKey());
    node.put("moduleArtifactRoot", reference.moduleArtifactRoot().value());
    node.put("moduleReceiptId", reference.moduleReceiptId().value());
    node.put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
    return node;
  }

  private static ModulePublicationReference moduleReference(ObjectNode node) {
    requireFields(
        node, Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
    ObjectNode address = object(node, "address");
    requireFields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
    JsonNode moduleNumber = address.get("moduleNumber");
    if (moduleNumber == null || !moduleNumber.isInt() || moduleNumber.intValue() < 1) {
      throw invalid();
    }
    return new ModulePublicationReference(
        new org.sourceanalysis.app.artifact.AnalysisStepModuleAddress(
            AnalysisRunId.parse(text(address, "runId")),
            AnalysisStepKey.parse(text(address, "analysisStepKey")),
            moduleNumber.intValue(),
            text(address, "moduleKey")),
        org.sourceanalysis.app.artifact.ModuleArtifactRoot.parse(text(node, "moduleArtifactRoot")),
        org.sourceanalysis.app.artifact.ModuleReceiptId.parse(text(node, "moduleReceiptId")),
        Sha256Digest.parse(text(node, "moduleReceiptSha256")));
  }

  private static ObjectNode referenceNode(ArtifactReference reference) {
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    node.put("artifactId", reference.artifactId().value());
    node.put("sha256", reference.sha256().value());
    return node;
  }

  private static ObjectNode controlsNode(ArtifactControls controls) {
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    node.put("toolchainSha256", controls.toolchainSha256().value());
    node.put("profileSha256", controls.profileSha256().value());
    node.put("schemaBundleSha256", controls.schemaBundleSha256().value());
    if (controls.promptBundleSha256() == null) {
      node.putNull("promptBundleSha256");
    } else {
      node.put("promptBundleSha256", controls.promptBundleSha256().value());
    }
    node.set(
        "artifactPolicyRegistryRef",
        referenceNode(
            new ArtifactReference(
                controls.artifactPolicyRegistryRef().artifactId(),
                controls.artifactPolicyRegistryRef().sha256())));
    return node;
  }

  private static JsonNode nullableCopy(JsonNode value) {
    return value == null ? JsonNodeFactory.instance.nullNode() : value.deepCopy();
  }

  private static boolean sameCanonical(ObjectNode first, ObjectNode second) {
    if (isStreamedFrozen(first) || isStreamedFrozen(second)) {
      return isStreamedFrozen(first)
          && isStreamedFrozen(second)
          && sameCanonicalFrozen(first, second);
    }
    return Arrays.equals(
        CANONICAL.encodeCanonical(first).copyToByteArray(),
        CANONICAL.encodeCanonical(second).copyToByteArray());
  }

  /** Compares a closed frozen profile with the persisted request's typed profile. */
  private static boolean sameFrozenProfile(
      ObjectNode frozenProfile, OntologyProfile requestProfile) {
    requireFields(
        frozenProfile,
        Arrays.stream(OntologyProfile.class.getRecordComponents())
            .map(component -> component.getName())
            .collect(java.util.stream.Collectors.toUnmodifiableSet()));
    for (String field :
        List.of("excludedMethodKeys", "excludedPathFragments", "specificMethodPathFragments")) {
      LinkedHashSet<String> members = new LinkedHashSet<>();
      for (JsonNode member : array(frozenProfile, field)) {
        if (!member.isTextual()
            || member.textValue().isBlank()
            || !members.add(member.textValue())) {
          throw invalid();
        }
      }
    }
    if (!frozenProfile.path("excludeConstructors").isBoolean()) {
      throw invalid();
    }
    for (String field :
        List.of(
            "ratioNumerator",
            "ratioDenominator",
            "minimumCommonFeatures",
            "maxSpecificFrequency")) {
      JsonNode value = frozenProfile.get(field);
      if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
        throw invalid();
      }
    }
    for (String field : List.of("maxModelInputBytes", "maxModelOutputBytes")) {
      JsonNode value = frozenProfile.get(field);
      if (value == null || !value.isIntegralNumber()) {
        throw invalid();
      }
    }
    try {
      return JSON.treeToValue(frozenProfile, OntologyProfile.class).equals(requestProfile);
    } catch (com.fasterxml.jackson.core.JsonProcessingException | RuntimeException malformed) {
      throw invalid();
    }
  }

  private static JsonNode readDocument(Path path) throws IOException {
    return SourceAnalysisExecution.readConfiguration(path, CANONICAL);
  }

  private static Path canonicalDirectory(String configured) {
    try {
      Path value = Path.of(configured);
      if (!value.isAbsolute()
          || !value.normalize().equals(value)
          || Files.isSymbolicLink(value)
          || !Files.isDirectory(value, LinkOption.NOFOLLOW_LINKS)) {
        throw invalid();
      }
      Path real = value.toRealPath();
      if (!real.equals(value)) {
        throw invalid();
      }
      return real;
    } catch (IOException | SecurityException invalid) {
      throw invalid();
    }
  }

  private static Path canonicalFile(String configured) {
    try {
      Path value = Path.of(configured);
      if (!value.isAbsolute()
          || !value.normalize().equals(value)
          || Files.isSymbolicLink(value)
          || !Files.isRegularFile(value, LinkOption.NOFOLLOW_LINKS)) {
        throw invalid();
      }
      Path real = value.toRealPath();
      if (!real.equals(value)) {
        throw invalid();
      }
      return real;
    } catch (IOException | SecurityException invalid) {
      throw invalid();
    }
  }

  private static CanonicalArtifactPolicyRegistry loadRegistry(Path path) {
    try {
      return CanonicalArtifactPolicyRegistry.load(
          ImmutableBytes.copyOf(Files.readAllBytes(path)), CANONICAL);
    } catch (IOException | RuntimeException invalid) {
      throw invalid();
    }
  }

  private static void requireFields(ObjectNode object, Set<String> expected) {
    Set<String> actual = new LinkedHashSet<>();
    object.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) {
      throw invalid();
    }
  }

  private static ObjectNode object(ObjectNode parent, String name) {
    if (!(parent.get(name) instanceof ObjectNode value)) {
      throw invalid();
    }
    return value;
  }

  private static ArrayNode array(ObjectNode parent, String name) {
    if (!(parent.get(name) instanceof ArrayNode value)) {
      throw invalid();
    }
    return value;
  }

  private static String text(ObjectNode object, String name) {
    JsonNode value = object.get(name);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw invalid();
    }
    return value.textValue();
  }

  private static int positiveInt(ObjectNode object, String name) {
    JsonNode value = object.get(name);
    if (value == null || !value.isInt() || value.intValue() <= 0) {
      throw invalid();
    }
    return value.intValue();
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("CONFIGURATION_INVALID");
  }

  private enum Target {
    SINGLE,
    CATALOG,
    REFINEMENT;

    private boolean requiresFirstRound() {
      return this == CATALOG || this == REFINEMENT;
    }

    private static Target parse(String value) {
      return switch (value) {
        case "ontology-single" -> SINGLE;
        case "ontology-catalog" -> CATALOG;
        case "ontology-refinement" -> REFINEMENT;
        default -> throw invalid();
      };
    }
  }

  private enum Operation {
    START,
    EXECUTE,
    INSPECT,
    ARTIFACT
  }

  private record Arguments(
      Operation operation,
      Target target,
      AnalysisRunId runId,
      AnalysisRunId firstRoundModelBatch,
      Path refinementPlan,
      BusinessOutputArtifactKey key,
      int maxBytes,
      boolean scoped,
      List<String> includeEntryIds,
      int maxStarts,
      OntologyUseKind readingKind,
      List<AnalysisRunId> prerequisiteRunIds,
      boolean json,
      String taskRef,
      boolean fastScoped,
      List<String> affectedTaskRefs,
      Path nativeCorrectionGoal) {

    private Arguments(
        Operation operation,
        Target target,
        AnalysisRunId runId,
        AnalysisRunId firstRoundModelBatch,
        Path refinementPlan,
        BusinessOutputArtifactKey key,
        int maxBytes,
        boolean scoped,
        List<String> includeEntryIds,
        int maxStarts,
        OntologyUseKind readingKind,
        List<AnalysisRunId> prerequisiteRunIds,
        boolean json,
        String taskRef) {
      this(operation, target, runId, firstRoundModelBatch, refinementPlan, key, maxBytes,
          scoped, includeEntryIds, maxStarts, readingKind, prerequisiteRunIds, json, taskRef,
          false, List.of(), null);
    }

    private Arguments(
        Operation operation,
        Target target,
        AnalysisRunId runId,
        AnalysisRunId firstRoundModelBatch,
        Path refinementPlan,
        BusinessOutputArtifactKey key,
        int maxBytes,
        boolean scoped,
        List<String> includeEntryIds,
        int maxStarts,
        OntologyUseKind readingKind,
        List<AnalysisRunId> prerequisiteRunIds,
        boolean json) {
      this(
          operation,
          target,
          runId,
          firstRoundModelBatch,
          refinementPlan,
          key,
          maxBytes,
          scoped,
          includeEntryIds,
          maxStarts,
          readingKind,
          prerequisiteRunIds,
          json,
          null);
    }

    private Arguments(
        Operation operation,
        Target target,
        AnalysisRunId runId,
        AnalysisRunId firstRoundModelBatch,
        Path refinementPlan,
        BusinessOutputArtifactKey key,
        int maxBytes,
        boolean json) {
      this(
          operation,
          target,
          runId,
          firstRoundModelBatch,
          refinementPlan,
          key,
          maxBytes,
          false,
          List.of(),
          0,
          null,
          List.of(),
          json);
    }

    private static Arguments parse(String operation, List<String> options) {
      List<String> ordinaryOptions = new ArrayList<>();
      java.util.TreeSet<String> includeEntries = new java.util.TreeSet<>();
      java.util.TreeSet<String> affectedRefs = new java.util.TreeSet<>();
      java.util.TreeMap<String, AnalysisRunId> priorIds = new java.util.TreeMap<>();
      for (int index = 0; index < options.size(); index += 2) {
        if (index + 1 >= options.size()) throw invalid();
        String name = options.get(index);
        String value = options.get(index + 1);
        if ("--include-entry".equals(name)) {
          if (!"start".equals(operation) || value.isBlank() || !includeEntries.add(value)) {
            throw invalid();
          }
        } else if ("--affected-task-ref".equals(name)) {
          if (!"start".equals(operation) || value.isBlank() || !affectedRefs.add(value)) {
            throw invalid();
          }
        } else if ("--prerequisite-run".equals(name)) {
          if (!"start".equals(operation)) throw invalid();
          AnalysisRunId id = AnalysisRunId.parse(value);
          if (priorIds.putIfAbsent(id.value(), id) != null) throw invalid();
        } else {
          ordinaryOptions.add(name);
          ordinaryOptions.add(value);
        }
      }
      Map<String, String> values = optionMap(ordinaryOptions);
      boolean json = values.containsKey("--format");
      if (json && (!"json".equals(values.get("--format")) || "artifact".equals(operation)))
        throw invalid();
      return switch (operation) {
        case "start" -> {
          requireOnly(
              values,
              Set.of(
                  "--target",
                  "--first-round-model-batch",
                  "--refinement-plan",
                  "--native-correction-goal",
                  "--scope",
                  "--max-starts",
                  "--reading-kind",
                  "--service-tier",
                  "--prerequisite-run",
                  "--format"));
          Target target = Target.parse(required(values, "--target"));
          boolean scoped = values.containsKey("--scope");
          int maxStarts = 0;
          if (scoped) {
            if (!"frontend-registered".equals(values.get("--scope"))
                || target == Target.REFINEMENT) {
              throw invalid();
            }
            try {
              maxStarts = Integer.parseInt(required(values, "--max-starts"));
            } catch (NumberFormatException malformed) {
              throw invalid();
            }
            if (maxStarts <= 0
                || values.containsKey("--first-round-model-batch")
                || values.containsKey("--refinement-plan")
                || (!priorIds.isEmpty() && target != Target.CATALOG)) {
              throw invalid();
            }
          } else if (!includeEntries.isEmpty()
              || !affectedRefs.isEmpty()
              || values.containsKey("--max-starts")
              || values.containsKey("--reading-kind")
              || values.containsKey("--service-tier")
              || !priorIds.isEmpty()) {
            throw invalid();
          }
          boolean fastScoped = values.containsKey("--service-tier");
          if (fastScoped && !"fast".equals(values.get("--service-tier"))) throw invalid();
          var first =
              values.containsKey("--first-round-model-batch")
                  ? AnalysisRunId.parse(values.get("--first-round-model-batch"))
                  : null;
          Path plan =
              values.containsKey("--refinement-plan")
                  ? declaredAbsoluteFile(values.get("--refinement-plan"), false)
                  : null;
          OntologyUseKind kind = null;
          if (values.containsKey("--reading-kind")) {
            try {
              kind =
                  OntologyUseKind.valueOf(
                      values
                          .get("--reading-kind")
                          .replace('-', '_')
                          .toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException malformed) {
              throw invalid();
            }
            if ((target == Target.SINGLE) != (kind == OntologyUseKind.LOCAL)) throw invalid();
            if ((kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING)
                && priorIds.isEmpty()) throw invalid();
          }
          Path nativeGoal = values.containsKey("--native-correction-goal")
              ? declaredAbsoluteFile(values.get("--native-correction-goal"), false) : null;
          if (nativeGoal != null && (!scoped || target != Target.CATALOG
              || kind != OntologyUseKind.REFERENCE || affectedRefs.size() != 1)) throw invalid();
          yield new Arguments(
              Operation.START,
              target,
              null,
              first,
              plan,
              null,
              0,
              scoped,
              List.copyOf(includeEntries),
              maxStarts,
              kind,
              List.copyOf(priorIds.values()),
              json,
              null,
              fastScoped,
              List.copyOf(affectedRefs),
              nativeGoal);
        }
        case "execute-step" -> {
          requireOnly(
              values,
              Set.of(
                  "--target",
                  "--run",
                  "--first-round-model-batch",
                  "--refinement-plan",
                  "--format"));
          Target target = Target.parse(required(values, "--target"));
          AnalysisRunId first =
              values.containsKey("--first-round-model-batch")
                  ? AnalysisRunId.parse(values.get("--first-round-model-batch"))
                  : null;
          Path plan =
              values.containsKey("--refinement-plan")
                  ? declaredAbsoluteFile(values.get("--refinement-plan"), false)
                  : null;
          yield new Arguments(
              Operation.EXECUTE,
              target,
              AnalysisRunId.parse(required(values, "--run")),
              first,
              plan,
              null,
              0,
              json);
        }
        case "inspect" -> {
          requireOnly(values, Set.of("--run", "--format", "--target", "--refinement-plan"));
          boolean compactIntent = values.containsKey("--target") || values.containsKey("--refinement-plan");
          if (compactIntent && (!json || !"ontology-refinement".equals(values.get("--target"))
              || !values.containsKey("--refinement-plan"))) throw invalid();
          Path plan = compactIntent ? declaredAbsoluteFile(values.get("--refinement-plan"), false) : null;
          yield new Arguments(
              Operation.INSPECT,
              compactIntent ? Target.REFINEMENT : null,
              AnalysisRunId.parse(required(values, "--run")),
              null,
              plan,
              null,
              0,
              json);
        }
        case "artifact" -> {
          requireOnly(values, Set.of("--run", "--key", "--max-bytes", "--task-ref"));
          int max;
          try {
            max = Integer.parseInt(required(values, "--max-bytes"));
          } catch (NumberFormatException invalid) {
            throw invalid();
          }
          if (max <= 0) {
            throw invalid();
          }
          BusinessOutputArtifactKey key;
          try {
            key = BusinessOutputArtifactKey.valueOf(required(values, "--key"));
          } catch (IllegalArgumentException invalid) {
            throw invalid();
          }
          String taskRef = values.get("--task-ref");
          if ((key == BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU
                  || key == BusinessOutputArtifactKey.ONTOLOGY_TASK_RESULT
                  || key == BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT)
              ? taskRef == null || taskRef.isBlank()
              : taskRef != null) throw invalid();
          yield new Arguments(
              Operation.ARTIFACT,
              null,
              AnalysisRunId.parse(required(values, "--run")),
              null,
              null,
              key,
              max,
              false,
              List.of(),
              0,
              null,
              List.of(),
              false,
              taskRef);
        }
        default -> throw invalid();
      };
    }

    private static Map<String, String> optionMap(List<String> options) {
      Map<String, String> result = new LinkedHashMap<>();
      for (int index = 0; index < options.size(); index += 2) {
        if (index + 1 >= options.size()
            || !options.get(index).startsWith("--")
            || options.get(index + 1).isBlank()
            || result.putIfAbsent(options.get(index), options.get(index + 1)) != null) {
          throw invalid();
        }
      }
      return result;
    }

    private static void requireOnly(Map<String, String> values, Set<String> allowed) {
      if (!allowed.containsAll(values.keySet())) {
        throw invalid();
      }
    }

    private static String required(Map<String, String> values, String name) {
      String value = values.get(name);
      if (value == null || value.isBlank()) {
        throw invalid();
      }
      return value;
    }
  }

  /** Closed, file-verified private plan transport for one refinement run. */
  private enum SeparatedBusinessProfile {
    SEAL_SEMANTIC_HANDOFF,
    DERIVE_REVIEWED_BUSINESS_VIEW
  }

  /** A private declaration only; loading the plan does not open the declared file. */
  private record SeparatedFileDeclaration(Path file, String sha256) {
    private static SeparatedFileDeclaration parse(ObjectNode node) {
      requireFields(node, Set.of("file", "sha256"));
      String file = text(node, "file");
      Path path;
      try {
        path = Path.of(file);
      } catch (RuntimeException malformed) {
        throw invalid();
      }
      if (!path.isAbsolute() || !path.equals(path.normalize()) || !file.equals(path.toString())) {
        throw invalid();
      }
      String digest = text(node, "sha256");
      requireHash(digest);
      return new SeparatedFileDeclaration(path, digest);
    }
  }

  private record CorrespondenceDeclaration(String runId, String taskKey, String outcomeSha256) {
    private static CorrespondenceDeclaration parse(ObjectNode node) {
      requireFields(node, Set.of("runId", "taskKey", "outcomeSha256"));
      String runId = text(node, "runId");
      String taskKey = text(node, "taskKey");
      String outcomeSha256 = text(node, "outcomeSha256");
      requireHash(runId);
      requireHash(outcomeSha256);
      return new CorrespondenceDeclaration(runId, taskKey, outcomeSha256);
    }
  }

  /** Closed declaration for separated execution; source authentication occurs during execution. */
  private record SeparatedBusinessPlan(
      Path path,
      String sha256,
      ObjectNode document,
      SeparatedBusinessProfile profile,
      ModulePublicationReference currentCheckpoint,
      ModulePublicationReference reviewedCheckpoint,
      SeparatedFileDeclaration retainedRecipe,
      SeparatedFileDeclaration archiveInventory,
      CorrespondenceDeclaration correspondenceReview,
      ModulePublicationReference semanticHandoffCheckpoint,
      boolean verifyFullArchive,
      SeparatedFileDeclaration adoptionPlan,
      ModulePublicationReference baseViewCheckpoint) {
    private static final int MAX_PLAN_BYTES = 1_048_576;

    private static SeparatedBusinessPlan load(Path declared) {
      Path real = realRegularFile(declared, false);
      byte[] bytes = boundedBytes(real);
      if (bytes.length > MAX_PLAN_BYTES) throw invalid();
      return parse(real, bytes);
    }

    private static SeparatedBusinessPlan detect(Path declared) {
      Path real = realRegularFile(declared, false);
      byte[] bytes = boundedBytes(real);
      if (bytes.length > MAX_PLAN_BYTES) return null;
      JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(parsed instanceof ObjectNode object)
          || !Set.of("ontology-refinement-plan-v10", "ontology-refinement-plan-v11", "ontology-refinement-plan-v12", "ontology-refinement-plan-v13", "ontology-refinement-plan-v14", "ontology-refinement-plan-v15", "ontology-refinement-plan-v16", "ontology-refinement-plan-v17", "ontology-refinement-plan-v19", "ontology-refinement-plan-v20", "ontology-refinement-plan-v21", "ontology-refinement-plan-v22", "ontology-refinement-plan-v23", "ontology-refinement-plan-v24", EVIDENCE_HISTORY_PLAN,
                  OntologyCitationLifecycleContract.LIVE_PLAN, OntologyCitationLifecycleContract.HISTORY_PLAN)
              .contains(object.path("schemaVersion").asText())) return null;
      return parse(real, bytes);
    }

    private static byte[] boundedBytes(Path real) {
      byte[] bytes;
      try (var stream = Files.newInputStream(real)) {
        bytes = stream.readNBytes(MAX_PLAN_BYTES + 1);
      } catch (IOException | SecurityException failure) {
        throw invalid();
      }
      return bytes;
    }

    private static SeparatedBusinessPlan parse(Path real, byte[] bytes) {
      if (bytes.length > MAX_PLAN_BYTES) throw invalid();
      JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
      if (!(parsed instanceof ObjectNode plan)
          || !Set.of("ontology-refinement-plan-v10", "ontology-refinement-plan-v11", "ontology-refinement-plan-v12", "ontology-refinement-plan-v13", "ontology-refinement-plan-v14", "ontology-refinement-plan-v15", "ontology-refinement-plan-v16", "ontology-refinement-plan-v17", "ontology-refinement-plan-v19", "ontology-refinement-plan-v20", "ontology-refinement-plan-v21", "ontology-refinement-plan-v22", "ontology-refinement-plan-v23", "ontology-refinement-plan-v24", EVIDENCE_HISTORY_PLAN,
                  OntologyCitationLifecycleContract.LIVE_PLAN, OntologyCitationLifecycleContract.HISTORY_PLAN)
              .contains(text(plan, "schemaVersion"))) throw invalid();
      boolean adopted = Set.of("ontology-refinement-plan-v11", "ontology-refinement-plan-v12", "ontology-refinement-plan-v13", "ontology-refinement-plan-v14").contains(text(plan, "schemaVersion"));
      SeparatedBusinessProfile profile;
      try {
        profile = SeparatedBusinessProfile.valueOf(text(plan, "profile"));
      } catch (IllegalArgumentException malformed) {
        throw invalid();
      }
      if (!array(plan, "tasks").isEmpty()) throw invalid();
      boolean live = Set.of("ontology-refinement-plan-v22", "ontology-refinement-plan-v23", "ontology-refinement-plan-v24", OntologyCitationLifecycleContract.LIVE_PLAN).contains(text(plan, "schemaVersion"));
      boolean evidenceHistory = Set.of(EVIDENCE_HISTORY_PLAN, OntologyCitationLifecycleContract.HISTORY_PLAN).contains(text(plan,"schemaVersion"));
      boolean currentCorrection = "ontology-refinement-plan-v17".equals(text(plan, "schemaVersion"));
      boolean composition = "ontology-refinement-plan-v19".equals(text(plan, "schemaVersion"));
      boolean atomic = "ontology-refinement-plan-v21".equals(text(plan,"schemaVersion"));
      boolean scoped = atomic || "ontology-refinement-plan-v20".equals(text(plan, "schemaVersion"));
      if (currentCorrection || composition || scoped || live || evidenceHistory || "ontology-refinement-plan-v16".equals(text(plan, "schemaVersion"))) {
        Set<String> fields = new LinkedHashSet<>(Set.of("schemaVersion", "profile", "semanticHandoffCheckpoint", "baseViewCheckpoint", "tasks"));
        if (currentCorrection) fields.add("currentRecordCorrections");
        if (composition) fields.addAll(Set.of("reviewedCompositions", "expectedReviewAuthor", "expectedBaseCatalogSha256"));
        if (scoped) fields.addAll(Set.of("scopedRelations", "mode", atomic?"expectedReviewJobs":"expectedReviewAuthor", "expectedBaseCatalogSha256"));
        if (evidenceHistory) fields.addAll(Set.of("mode","expectedBaseCatalogSha256","evidenceHistorySelection"));
        if (live) fields.addAll(Set.of("scopedLiveScope", "mode", "readingBudget", "expectedBaseCatalogSha256"));
        requireFields(plan, fields);
        if (profile != SeparatedBusinessProfile.DERIVE_REVIEWED_BUSINESS_VIEW) throw invalid();
        ModulePublicationReference handoff = checkpoint(object(plan, "semanticHandoffCheckpoint"));
        ModulePublicationReference base = checkpoint(object(plan, "baseViewCheckpoint"));
        if (handoff.equals(base)) throw invalid();
        if (currentCorrection) validateCurrentRecordCorrection(plan);
        if (evidenceHistory) {
          if (!EVIDENCE_HISTORY_MODE.equals(text(plan,"mode"))) throw invalid();
          requireHash(text(plan,"expectedBaseCatalogSha256"));
          ObjectNode choice = object(plan,"evidenceHistorySelection");
          requireFields(choice,Set.of("oldAdoptionCheckpoint","oldItemRef","oldCitationIndex","successorItemRef","successorCitationIndex"));
          var old = checkpoint(object(choice,"oldAdoptionCheckpoint"));
          if (old.equals(handoff) || old.equals(base)
              || !text(choice,"oldItemRef").matches("native:atom:[0-9a-f]{64}")
              || !text(choice,"successorItemRef").matches("native:atom:[0-9a-f]{64}")
              || choice.path("oldItemRef").equals(choice.path("successorItemRef"))) throw invalid();
          for (String k : List.of("oldCitationIndex","successorCitationIndex"))
            if (!choice.path(k).isIntegralNumber() || !choice.path(k).canConvertToInt() || choice.path(k).intValue()<0) throw invalid();
        }
        if (live) {
          if (!"READ_REVIEW_ADOPT".equals(text(plan, "mode"))) throw invalid();
          SeparatedFileDeclaration.parse(object(plan, "scopedLiveScope"));
          ObjectNode budget = object(plan, "readingBudget");
          requireFields(budget, Set.of("maxNewStarts", "maxConcurrency"));
          if (positiveInt(budget, "maxNewStarts") > 10 || positiveInt(budget, "maxConcurrency") > 6
              || positiveInt(budget, "maxConcurrency") > positiveInt(budget, "maxNewStarts")) throw invalid();
          requireHash(text(plan, "expectedBaseCatalogSha256"));
        }
        if (scoped) {
          if (!"ADOPT_SAVED_READINGS".equals(text(plan, "mode"))) throw invalid();
          SeparatedFileDeclaration.parse(object(plan, "scopedRelations"));
          if(atomic){
            ObjectNode jobs=object(plan,"expectedReviewJobs");if(jobs.isEmpty())throw invalid();
            jobs.fields().forEachRemaining(e->{ObjectNode job=(ObjectNode)e.getValue();requireFields(job,Set.of("correctionRequestSha256","reviewRequestSha256","allowedIssueRefs","sourceBasis"));
              requireHash(text(job,"correctionRequestSha256"));requireHash(text(job,"reviewRequestSha256"));
              if(text(job,"correctionRequestSha256").equals(text(job,"reviewRequestSha256"))||array(job,"allowedIssueRefs").isEmpty()||!text(job,"sourceBasis").matches("snapshot:[0-9a-f]{64}"))throw invalid();
              Set<String> seen=new LinkedHashSet<>();for(JsonNode id:array(job,"allowedIssueRefs"))if(!id.isTextual()||id.asText().isBlank()||!seen.add(id.asText()))throw invalid();
            });
          }else text(plan, "expectedReviewAuthor");
          requireHash(text(plan, "expectedBaseCatalogSha256"));
        }
        if (composition) {
          SeparatedFileDeclaration.parse(object(plan, "reviewedCompositions"));
          text(plan, "expectedReviewAuthor"); requireHash(text(plan, "expectedBaseCatalogSha256"));
        }
        return new SeparatedBusinessPlan(real, OntologyConfiguredRuntime.sha256(bytes), plan.deepCopy(), profile,
            null, null, null, null, null, handoff, false, null, base);
      }
      if ("ontology-refinement-plan-v15".equals(text(plan,"schemaVersion"))) {
        requireFields(plan, Set.of("schemaVersion","profile","baseViewCheckpoint","selection","verifyFullArchive","tasks"));
        if (profile != SeparatedBusinessProfile.DERIVE_REVIEWED_BUSINESS_VIEW || !plan.path("verifyFullArchive").isBoolean()) throw invalid();
        ObjectNode selection = object(plan,"selection");
        requireFields(selection, Set.of("schemaVersion","scopes"));
        if (!"ontology-scoped-reference-selection-v1".equals(text(selection,"schemaVersion")) || array(selection,"scopes").isEmpty()) throw invalid();
        for (JsonNode scope : array(selection,"scopes")) {
          requireFields((ObjectNode)scope, Set.of("legacyTypeRef","queryUseRef","pairs"));
          text((ObjectNode)scope,"legacyTypeRef"); text((ObjectNode)scope,"queryUseRef");
          if (array((ObjectNode)scope,"pairs").isEmpty()) throw invalid();
          for (JsonNode pair : scope.path("pairs")) {
            requireFields((ObjectNode)pair,Set.of("oldRecordRef","currentRecordRef"));
            text((ObjectNode)pair,"oldRecordRef");text((ObjectNode)pair,"currentRecordRef");
          }
        }
        return new SeparatedBusinessPlan(real, OntologyConfiguredRuntime.sha256(bytes),plan.deepCopy(),profile,
            null,null,null,null,null,null,plan.path("verifyFullArchive").booleanValue(),null,checkpoint(object(plan,"baseViewCheckpoint")));
      }
      if (profile == SeparatedBusinessProfile.SEAL_SEMANTIC_HANDOFF) {
        if (adopted) throw invalid();
        requireFields(plan, Set.of("schemaVersion", "profile", "currentCheckpoint",
            "reviewedCheckpoint", "retainedRecipe", "archiveInventory", "correspondenceReview",
            "tasks"));
        return new SeparatedBusinessPlan(real, OntologyConfiguredRuntime.sha256(bytes), plan.deepCopy(), profile,
            checkpoint(object(plan, "currentCheckpoint")), checkpoint(object(plan, "reviewedCheckpoint")),
            SeparatedFileDeclaration.parse(object(plan, "retainedRecipe")),
            SeparatedFileDeclaration.parse(object(plan, "archiveInventory")),
            CorrespondenceDeclaration.parse(object(plan, "correspondenceReview")), null, false, null, null);
      }
      Set<String> expectedFields = new LinkedHashSet<>(Set.of("schemaVersion", "profile",
          "semanticHandoffCheckpoint", "verifyFullArchive", "tasks"));
      if (adopted) expectedFields.add("adoptionPlan");
      requireFields(plan, expectedFields);
      JsonNode verifyFullArchive = plan.get("verifyFullArchive");
      if (!verifyFullArchive.isBoolean()) throw invalid();
      return new SeparatedBusinessPlan(real, OntologyConfiguredRuntime.sha256(bytes), plan.deepCopy(), profile,
          null, null, null, null, null, checkpoint(object(plan, "semanticHandoffCheckpoint")),
          verifyFullArchive.booleanValue(),
          adopted ? SeparatedFileDeclaration.parse(object(plan, "adoptionPlan")) : null, null);
    }

    /** Validates declarations only; policy/history/source authentication belongs to execution. */
    private static void validateCurrentRecordCorrection(ObjectNode plan) {
      ArrayNode corrections = array(plan, "currentRecordCorrections");
      if (corrections.size() != 1 || !(corrections.get(0) instanceof ObjectNode correction)) {
        throw invalid();
      }
      boolean request = correction.has("newRequest");
      if (request == correction.has("adoptSavedPatch")) throw invalid();
      requireFields(correction, Set.of("historicalPolicies", request ? "newRequest" : "adoptSavedPatch"));
      Set<Path> historicalFiles = new LinkedHashSet<>();
      for (JsonNode value : array(correction, "historicalPolicies")) {
        if (!(value instanceof ObjectNode declaration)) throw invalid();
        if (!historicalFiles.add(SeparatedFileDeclaration.parse(declaration).file())) throw invalid();
      }
      ObjectNode branch = object(correction, request ? "newRequest" : "adoptSavedPatch");
      if (request) {
        requireFields(branch, Set.of("policy"));
        SeparatedFileDeclaration.parse(object(branch, "policy"));
        return;
      }
      requireFields(branch, Set.of("policy", "candidate", "acceptance", "expectedAuthor",
          "expectedCurrentEditBeforeSha256", "expectedViewBeforeSha256"));
      SeparatedFileDeclaration.parse(object(branch, "policy"));
      SeparatedFileDeclaration.parse(object(branch, "acceptance"));
      text(branch, "expectedAuthor");
      requireHash(text(branch, "expectedCurrentEditBeforeSha256"));
      requireHash(text(branch, "expectedViewBeforeSha256"));
      ObjectNode candidate = object(branch, "candidate");
      requireFields(candidate, Set.of("runId", "taskKey", "inputFingerprint",
          "outcomeSha256", "rawSha256", "afterSha256"));
      try {
        AnalysisRunId.parse(text(candidate, "runId"));
      } catch (IllegalArgumentException malformed) {
        throw invalid();
      }
      text(candidate, "taskKey");
      for (String digest : Set.of("inputFingerprint", "outcomeSha256", "rawSha256", "afterSha256")) {
        requireHash(text(candidate, digest));
      }
    }

    boolean currentRecordCorrection() { return "ontology-refinement-plan-v17".equals(document.path("schemaVersion").asText()); }
    boolean usesSemanticCitationPublication() {
      return Set.of(OntologyCitationLifecycleContract.LIVE_PLAN, OntologyCitationLifecycleContract.HISTORY_PLAN)
          .contains(document.path("schemaVersion").asText());
    }
    boolean evidenceHistory(){return Set.of(EVIDENCE_HISTORY_PLAN, OntologyCitationLifecycleContract.HISTORY_PLAN)
        .contains(document.path("schemaVersion").asText());}
    boolean scopedLive(){return "ontology-refinement-plan-v22".equals(document.path("schemaVersion").asText()) || scopedLiveV2();}
    boolean scopedLiveV3(){return Set.of("ontology-refinement-plan-v24", OntologyCitationLifecycleContract.LIVE_PLAN)
        .contains(document.path("schemaVersion").asText());}
    boolean scopedLiveV2(){return scopedLiveV3() || "ontology-refinement-plan-v23".equals(document.path("schemaVersion").asText());}
    boolean scopedRepairs(){return "ontology-refinement-plan-v21".equals(document.path("schemaVersion").asText());}
    boolean scopedRelations() { return scopedRepairs() || "ontology-refinement-plan-v20".equals(document.path("schemaVersion").asText()); }
    boolean reviewedCompositions() { return "ontology-refinement-plan-v19".equals(document.path("schemaVersion").asText()); }
    boolean compactReadiness() { return "ontology-refinement-plan-v16".equals(document.path("schemaVersion").asText()); }
    boolean scopedReference() { return baseViewCheckpoint != null && !compactReadiness() && !currentRecordCorrection() && !reviewedCompositions() && !scopedRelations() && !scopedLive() && !evidenceHistory(); }
    ModulePublicationReference inputCheckpoint() {
      return evidenceHistory() || scopedLive() || scopedRelations() || reviewedCompositions() || currentRecordCorrection() || scopedReference() || compactReadiness() ? baseViewCheckpoint : profile == SeparatedBusinessProfile.SEAL_SEMANTIC_HANDOFF ? currentCheckpoint : semanticHandoffCheckpoint;
    }

    @Override
    public ObjectNode document() {
      return document.deepCopy();
    }

    private static ModulePublicationReference checkpoint(ObjectNode node) {
      ModulePublicationReference reference = OntologyPublicationSupport.metadataModuleReference(node);
      if (!(reference.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
          || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
          || address.moduleNumber() != 6
          || !"ontology-catalog-publisher".equals(address.moduleKey())
          || reference.moduleArtifactRoot() == null
          || reference.moduleReceiptId() == null
          || reference.moduleReceiptSha256() == null) throw invalid();
      return reference;
    }
  }

  private record RefinementPlan(
      Path path,
      ObjectNode document,
      String sha256,
      String planId,
      ModulePublicationReference baseCatalogCheckpoint,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      RefinementFileReference privateImport,
      RefinementFileReference historicalReplay,
      RefinementFileReference reviewedSupplement,
      RefinementFileReference recordCorrectionPolicy,
      RefinementFileReference businessViewRecipe,
      List<RefinementTaskPlan> tasks) {

    private RefinementPlan {
      path = java.util.Objects.requireNonNull(path, "refinement plan path");
      document = java.util.Objects.requireNonNull(document, "refinement plan document").deepCopy();
      if (sha256 == null || sha256.isBlank()) throw invalid();
      requireHash(sha256);
      if (planId == null || planId.isBlank()) throw invalid();
      baseCatalogCheckpoint =
          java.util.Objects.requireNonNull(
              baseCatalogCheckpoint, "refinement base catalog checkpoint");
      scope = java.util.Objects.requireNonNull(scope, "refinement scope");
      budget = java.util.Objects.requireNonNull(budget, "refinement budget");
      tasks = List.copyOf(tasks);
    }

    private boolean requiresFrozenSourceTexts() {
      return historicalReplay != null
          || reviewedSupplement != null
          || recordCorrectionPolicy != null
          || businessViewRecipe != null
          || (PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(document.path("schemaVersion").asText())
              && document.path("protectedByTargetCorrection").isObject())
          || !tasks.isEmpty();
    }

    private boolean isLegacyRefinement() {
      return isLegacyRefinementPlan(document);
    }

    private boolean isReviewedSupplementRefinement() {
      return isReviewedSupplementRefinementPlan(document);
    }

    private boolean isProtectedRecordCorrection() {
      return isProtectedRecordCorrectionPlan(document);
    }

    private boolean isScopedBusinessView() {
      return isScopedBusinessViewPlan(document);
    }

    private boolean isReviewedScopedBusinessView() {
      return isReviewedScopedBusinessViewPlan(document);
    }

    private boolean isNativeRelationReplacement() {
      return isNativeRelationReplacementPlan(document);
    }

    private boolean isProtectedScopedCorrection() {
      return isProtectedScopedCorrectionPlan(document);
    }

    private boolean isCanonicalRelationAdoption() {
      return isCanonicalRelationAdoptionPlan(document);
    }

    private boolean isProtectedTargetCorrection() {
      return PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(document.path("schemaVersion").asText());
    }

    private boolean usesReferenceBindingContract() {
      return isNativeRelationReplacement() || isProtectedScopedCorrection();
    }

    private static RefinementPlan load(Path declared) {
      Path real =
          realRegularFile(java.util.Objects.requireNonNull(declared, "refinement plan"), false);
      byte[] bytes = readBytes(real);
      ObjectNode plan;
      try {
        JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
        if (!(parsed instanceof ObjectNode object)) throw invalid();
        plan = object;
      } catch (RuntimeException malformed) {
        throw invalid();
      }
      validateRefinementPlanWire(plan);
      if (PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(text(plan, "schemaVersion"))) {
        RefinementFileReference correction = RefinementFileReference.fromNullable(
            plan.get("protectedByTargetCorrection"), "protected by-target correction");
        if (correction == null || !plan.path("nativeRelationAdoptions").isNull())
          throw new IllegalArgumentException("REFINEMENT_PLAN_V9_EXECUTION_UNAVAILABLE");
        if (!correction.sha256().equals(OntologyConfiguredRuntime.sha256(readBytes(correction.path())))) throw invalid();
      }
      if (isCanonicalRelationAdoptionPlan(plan)) {
        RefinementFileReference adoption = RefinementFileReference.fromNullable(
            plan.get("nativeRelationAdoption"), "native relation adoption");
        if (adoption == null || !adoption.sha256().equals(OntologyConfiguredRuntime.sha256(readBytes(adoption.path())))) throw invalid();
      }
      String planId = text(plan, "planId");
      ModulePublicationReference base;
      try {
        base = (isCanonicalRelationAdoptionPlan(plan) || PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA.equals(text(plan, "schemaVersion")))
            ? moduleReference(object(plan, "baseCatalogCheckpoint"))
            : OntologyPublicationSupport.metadataModuleReference(object(plan, "baseCatalogCheckpoint"));
      } catch (IllegalArgumentException malformed) {
        throw invalid();
      }
      ObjectNode scopeNode = object(plan, "scope");
      requireFields(scopeNode, REFINEMENT_SCOPE_FIELDS);
      List<String> refs = strictSortedStrings(array(scopeNode, "taskRefs"));
      if (refs.isEmpty()) throw invalid();
      String scopeFingerprint = text(scopeNode, "fingerprint");
      requireHash(scopeFingerprint);
      ArrayNode canonicalRefs = JsonNodeFactory.instance.arrayNode();
      refs.forEach(canonicalRefs::add);
      if (!scopeFingerprint.equals(
          OntologyConfiguredRuntime.sha256(
              CANONICAL.encodeCanonical(canonicalRefs).copyToByteArray()))) {
        throw invalid();
      }
      ObjectNode budgetNode = object(plan, "budget");
      requireFields(budgetNode, REFINEMENT_BUDGET_FIELDS);
      OntologyRefinementInput.Budget budget =
          new OntologyRefinementInput.Budget(
              planId,
              positiveInt(budgetNode, "maxStarts"),
              positiveInt(budgetNode, "maxConcurrency"),
              0);
      JsonNode privateImport = plan.get("privateImport");
      JsonNode historicalReplay = plan.get("historicalReplay");
      if (privateImport == null || historicalReplay == null) throw invalid();
      RefinementFileReference privateImportReference =
          RefinementFileReference.fromNullable(privateImport, "private import");
      RefinementFileReference historicalReplayReference =
          RefinementFileReference.fromNullable(historicalReplay, "historical replay");
      RefinementFileReference reviewedSupplementReference =
          isLegacyRefinementPlan(plan)
              ? null
              : RefinementFileReference.fromNullable(
                  plan.get("reviewedSupplement"), "reviewed supplement");
      RefinementFileReference correctionPolicyReference =
          isProtectedRecordCorrectionPlan(plan) || isScopedBusinessViewPlan(plan)
              ? RefinementFileReference.fromNullable(
                  plan.get("recordCorrectionPolicy"), "record correction policy")
              : null;
      RefinementFileReference businessViewRecipeReference =
          isReviewedScopedBusinessViewPlan(plan)
              ? RefinementFileReference.fromNullable(
                  plan.get("businessViewRecipe"), "business view recipe")
              : null;
      if (businessViewRecipeReference != null
          && !businessViewRecipeReference
              .sha256()
              .equals(
                  OntologyConfiguredRuntime.sha256(readBytes(businessViewRecipeReference.path()))))
        throw invalid();
      ArrayNode taskNodes = array(plan, "tasks");
      List<RefinementTaskPlan> tasks = new ArrayList<>();
      for (JsonNode taskNode : taskNodes) {
        tasks.add(
            (isNativeRelationReplacementPlan(plan) || isProtectedScopedCorrectionPlan(plan))
                ? RefinementTaskPlan.fromScopedRelationTask(taskNode)
                : isScopedBusinessViewPlan(plan)
                ? RefinementTaskPlan.fromScoped(taskNode)
                : RefinementTaskPlan.from(taskNode));
      }
      if (tasks.stream().filter(task -> task.exactReuse() == null).count() > budget.maxStarts()) {
        throw invalid();
      }
      return new RefinementPlan(
          real,
          plan,
          OntologyConfiguredRuntime.sha256(bytes),
          planId,
          base,
          new OntologyRefinementInput.Scope(scopeFingerprint, refs),
          budget,
          privateImportReference,
          historicalReplayReference,
          reviewedSupplementReference,
          correctionPolicyReference,
          businessViewRecipeReference,
          tasks);
    }

    @Override
    public ObjectNode document() {
      return document.deepCopy();
    }
  }

  /** Private plan entry whose material is unavailable until the frozen Reader verifies it. */
  private record RefinementTaskPlan(
      ObjectNode task,
      ObjectNode actualInput,
      ObjectNode sourceMap,
      OntologyRefinementExecutionContext.ExactReuse exactReuse,
      String sourceMenuReceiptSha256,
      ObjectNode targetSlots) {
    private RefinementTaskPlan {
      task = java.util.Objects.requireNonNull(task, "refinement task").deepCopy();
      if ((actualInput == null) != (sourceMap == null)) {
        throw invalid();
      }
      actualInput = actualInput == null ? null : actualInput.deepCopy();
      sourceMap = sourceMap == null ? null : sourceMap.deepCopy();
      targetSlots = targetSlots == null ? null : targetSlots.deepCopy();
    }

    private static RefinementTaskPlan from(JsonNode wire) {
      if (!(wire instanceof ObjectNode entry)) {
        throw invalid();
      }
      boolean envelope = entry.has("task") || entry.has("material");
      if (!envelope) {
        if (entry.has("exactReuse")) throw invalid();
        return new RefinementTaskPlan(entry, null, null, null, null, null);
      }
      Set<String> fields =
          entry.has("exactReuse")
              ? Set.of("task", "material", "exactReuse")
              : Set.of("task", "material");
      requireFields(entry, fields);
      ObjectNode task = object(entry, "task");
      ObjectNode material = object(entry, "material");
      requireFields(material, Set.of("actualInput", "sourceMap"));
      return new RefinementTaskPlan(
          task,
          object(material, "actualInput"),
          object(material, "sourceMap"),
          entry.has("exactReuse") ? exactReuse(object(entry, "exactReuse")) : null,
          null, null);
    }

    private static RefinementTaskPlan fromScoped(JsonNode wire) {
      if (!(wire instanceof ObjectNode entry)) throw invalid();
      requireFields(
          entry,
          entry.has("exactReuse")
              ? Set.of("task", "sourceMenuReceiptSha256", "exactReuse")
              : Set.of("task", "sourceMenuReceiptSha256"));
      String receipt = text(entry, "sourceMenuReceiptSha256");
      requireHash(receipt);
      return new RefinementTaskPlan(
          object(entry, "task"),
          null,
          null,
          entry.has("exactReuse") ? exactReuse(object(entry, "exactReuse")) : null,
          receipt, null);
    }

    private static RefinementTaskPlan fromScopedRelationTask(JsonNode wire) {
      if (!(wire instanceof ObjectNode entry)) throw invalid();
      requireFields(entry, Set.of("task", "sourceMenuReceiptSha256", "targetSlots"));
      String receipt = text(entry, "sourceMenuReceiptSha256");
      requireHash(receipt);
      ObjectNode slots = object(entry, "targetSlots");
      if (slots.isEmpty()) throw invalid();
      return new RefinementTaskPlan(object(entry, "task"), null, null, null, receipt, slots);
    }

    private static OntologyRefinementExecutionContext.ExactReuse exactReuse(ObjectNode wire) {
      requireFields(wire, Set.of("priorRunId", "taskKey", "inputFingerprint", "rawSha256"));
      return new OntologyRefinementExecutionContext.ExactReuse(
          text(wire, "priorRunId"),
          text(wire, "taskKey"),
          text(wire, "inputFingerprint"),
          text(wire, "rawSha256"));
    }

    private boolean hasMaterial() {
      return actualInput != null;
    }

    @Override
    public ObjectNode task() {
      return task.deepCopy();
    }

    @Override
    public ObjectNode actualInput() {
      return actualInput == null ? null : actualInput.deepCopy();
    }

    @Override
    public ObjectNode sourceMap() {
      return sourceMap == null ? null : sourceMap.deepCopy();
    }
  }

  /** One explicit plan-addressed immutable file; it never expands into a directory scan. */
  private record RefinementFileReference(Path path, String sha256) {
    private RefinementFileReference {
      path = java.util.Objects.requireNonNull(path, "refinement file path");
      requireHash(sha256);
    }

    private static RefinementFileReference fromNullable(JsonNode value, String label) {
      if (value == null || value.isNull()) return null;
      if (!(value instanceof ObjectNode object)) throw invalid();
      requireFields(object, Set.of("path", "sha256"));
      Path declared;
      try {
        declared = Path.of(text(object, "path"));
      } catch (RuntimeException malformed) {
        throw invalid();
      }
      return new RefinementFileReference(realRegularFile(declared, false), text(object, "sha256"));
    }
  }

  private static final class OntologyInputFailure extends IllegalArgumentException {
    private OntologyInputFailure(String code) { super(code); }
  }

  private record Configuration(
      ObjectNode document,
      ObjectNode source,
      ObjectNode ontology,
      ObjectNode providerNode,
      Path runStore,
      Path preparedSourceArchive,
      Path journalDirectory,
      Path evidencePolicy,
      Path technicalPolicy,
      Path sourcePolicy,
      Path outputPolicy,
      int maxConcurrentJobs,
      ModelJobProviderConfiguration provider) {

    private boolean semanticUsePublication() {
      return OntologyUsePublicationContract.USER_CONFIGURATION.equals(document.path("schemaVersion").asText());
    }

    private String publicationSchema(String legacy) {
      return semanticUsePublication() ? OntologyUsePublicationContract.semanticSchema(legacy) : legacy;
    }

    private static Configuration load(Path configFile) throws IOException {
      JsonNode parsed = readDocument(configFile);
      if (!(parsed instanceof ObjectNode document)) {
        throw invalid();
      }
      if (!document.hasNonNull("ontology")) throw new OntologyInputFailure("ONTOLOGY_REQUIRED_INPUT: missing ontology");
      requireFields(document, ROOT_FIELDS);
      if (!Set.of(CONFIG_SCHEMA, OntologyUsePublicationContract.USER_CONFIGURATION)
          .contains(text(document, "schemaVersion"))) throw invalid();
      ObjectNode paths = object(document, "paths");
      ObjectNode policies = object(document, "policies");
      ObjectNode source = object(document, "source");
      ObjectNode ontology = object(document, "ontology");
      ObjectNode modelJobs = object(document, "modelJobs");
      requireFields(paths, PATH_FIELDS);
      requireFields(policies, POLICY_FIELDS);
      boolean semantic = OntologyUsePublicationContract.USER_CONFIGURATION.equals(text(document, "schemaVersion"));
      boolean namedOutput = loadRegistry(canonicalFile(text(policies, "output"))).reference()
          .equals(OntologyUsePublicationContract.policies(CANONICAL).reference());
      if (semantic != namedOutput) throw invalid();
      requireFields(source, SOURCE_FIELDS);
      List<String> missing = new ArrayList<>();
      for (String field : List.of("evidenceInput", "profile", "manifestFingerprint")) {
        if (!ontology.hasNonNull(field)) missing.add(field);
      }
      if (ontology.path("evidenceInput").isObject()) {
        for (String field : List.of("step05Reference", "expectedRunId", "independentlySelectedBasis", "expectedControls", "entrySchema"))
          if (!ontology.path("evidenceInput").hasNonNull(field)) missing.add("evidenceInput." + field);
      }
      if (ontology.path("profile").isObject()) {
        for (var component : OntologyProfile.class.getRecordComponents())
          if (!ontology.path("profile").hasNonNull(component.getName())) missing.add("profile." + component.getName());
      }
      if (!missing.isEmpty()) throw new OntologyInputFailure("ONTOLOGY_REQUIRED_INPUT: missing " + String.join(", ", missing));
      boolean navigation = ontology.hasNonNull("navigationPublication");
      boolean persistence = ontology.hasNonNull("persistencePublication");
      if (navigation != persistence) throw new OntologyInputFailure("ONTOLOGY_TECHNICAL_SUPPORT_PAIR_REQUIRED");
      requireFields(ontology, ONTOLOGY_FIELDS);
      requireFields(modelJobs, MODEL_JOB_FIELDS);
      // Validate the source reference shape at configuration time; the source itself is reopened
      // only by prepare(), never from a current checkout.
      stepReference(object(source, "preparedPublication"));
      ModelJobProviderConfiguration provider;
      try {
        provider = ModelJobProviderConfiguration.load(object(modelJobs, "provider"));
      } catch (RuntimeException invalid) {
        throw invalid();
      }
      if (provider.kind() != ModelProviderKind.CODEX_SUBSCRIPTION) {
        throw invalid();
      }
      return new Configuration(
          document.deepCopy(),
          source.deepCopy(),
          ontology.deepCopy(),
          object(modelJobs, "provider").deepCopy(),
          canonicalDirectory(text(paths, "runStore")),
          canonicalDirectory(text(paths, "preparedSourceArchive")),
          canonicalDirectory(text(paths, "journalDirectory")),
          canonicalFile(text(policies, "evidence")),
          canonicalFile(text(policies, "technical")),
          canonicalFile(text(policies, "sourcePreparation")),
          canonicalFile(text(policies, "output")),
          positiveInt(modelJobs, "maxConcurrentJobs"),
          provider);
    }
  }

  private record OpenedStores(
      RunStoreHandle store,
      Path preparedArchive,
      CanonicalArtifactPolicyRegistry evidencePolicies,
      CanonicalArtifactPolicyRegistry technicalPolicies,
      CanonicalArtifactPolicyRegistry sourcePolicies,
      CanonicalArtifactPolicyRegistry outputPolicies,
      CanonicalModuleArtifactStore evidenceModules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalAnalysisStepArtifactStore technicalSteps,
      CanonicalModuleArtifactStore sourceModules,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      CanonicalModuleArtifactStore outputModules)
      implements AutoCloseable {

    private static OpenedStores open(Configuration configuration) throws IOException {
      RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore());
      try {
        CanonicalArtifactPolicyRegistry evidence = loadRegistry(configuration.evidencePolicy());
        CanonicalArtifactPolicyRegistry technical = loadRegistry(configuration.technicalPolicy());
        CanonicalArtifactPolicyRegistry source = loadRegistry(configuration.sourcePolicy());
        CanonicalArtifactPolicyRegistry output = loadRegistry(configuration.outputPolicy());
        return new OpenedStores(
            store,
            configuration.preparedSourceArchive(),
            evidence,
            technical,
            source,
            output,
            new FileSystemCanonicalModuleArtifactStore(store, CANONICAL, evidence, STORE_LIMITS),
            new FileSystemCanonicalAnalysisStepArtifactStore(
                store, CANONICAL, evidence, STORE_LIMITS),
            new FileSystemCanonicalAnalysisStepArtifactStore(
                store, CANONICAL, technical, STORE_LIMITS),
            new FileSystemCanonicalModuleArtifactStore(store, CANONICAL, source, STORE_LIMITS),
            new FileSystemCanonicalAnalysisStepArtifactStore(
                store, CANONICAL, source, STORE_LIMITS),
            new FileSystemCanonicalModuleArtifactStore(store, CANONICAL, output, STORE_LIMITS));
      } catch (RuntimeException failure) {
        store.close();
        throw failure;
      }
    }

    // A borrowed view of this execution's store; only the outer owner closes the handle.
    private OpenedStores withOutputRegistry(CanonicalArtifactPolicyRegistry registry) {
      if (registry.reference().equals(outputPolicies.reference())) return this;
      return new OpenedStores(store, preparedArchive, evidencePolicies, technicalPolicies, sourcePolicies, registry,
          evidenceModules, evidenceSteps, technicalSteps, sourceModules, sourceSteps,
          new FileSystemCanonicalModuleArtifactStore(store, CANONICAL, registry, STORE_LIMITS));
    }

    @Override
    public void close() {
      store.close();
    }
  }

  private enum FrozenConfigurationKind {
    LEGACY_ENTITY_CATALOG_READING,
    USE_TASK_READING,
    LEGACY_CATALOG_REFINEMENT,
    REVIEWED_SUPPLEMENT_REFINEMENT,
    PROTECTED_RECORD_CORRECTION,
    SCOPED_USE_OR_BUSINESS_VIEW,
    REVIEWED_SCOPED_BUSINESS_VIEW,
    NATIVE_RELATION_REPLACEMENT,
    PROTECTED_SCOPED_CORRECTION,
    AFFECTED_SCOPED_TASK_READING,
    NATIVE_REFERENCE_ADOPTION_OR_CORRECTION,
    PROTECTED_TARGET_CORRECTION,
    SEPARATED_HANDOFF_OR_VIEW,
    LEGACY_REVIEWED_VIEW_ADOPTION,
    SEMANTIC_CURRENT_BUSINESS_VIEW,
    RESOLVED_SEMANTIC_BUSINESS_VIEW,
    PROTECTED_CORRESPONDENCE_BUSINESS_VIEW,
    INDEPENDENT_SOURCE_BUSINESS_VIEW,
    SCOPED_SOURCE_BUSINESS_VIEW,
    COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW,
    SCOPED_REFERENCE_BUSINESS_VIEW,
    COMPACT_BUSINESS_READINESS,
    CURRENT_RECORD_CORRECTION,
    PROJECTED_SCOPED_USE_READING,
    REVIEWED_COMPOSITIONS,
    SAVED_SCOPED_RELATIONS,
    SAVED_SCOPED_CORRECTIONS,
    SCOPED_LIVE_REVIEW,
    SCOPED_LIVE_DEPENDENCY_AND_REVIEW,
    SCOPED_LIVE_CITATION_REPLACEMENT,
    SOURCE_BOUND_FIRST_LAYER_VALIDATION,
    ADOPTED_CITATION_HISTORY_MIGRATION
  }

  private static boolean isAffectedVersion(FrozenConfigurationKind version) {
    return version == FrozenConfigurationKind.AFFECTED_SCOPED_TASK_READING || version == FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION;
  }

  private static String scopedPublicationProducer(FrozenConfiguration frozen) {
    if (OntologyUsePublicationContract.EXECUTION_CONFIGURATION.equals(
        frozen.document().path("schemaVersion").asText())) return OntologyUsePublicationContract.PRODUCER;
    return isAffectedVersion(frozen.kind()) ? "v9" : "v4";
  }

  private static boolean isStandardScopedVersion(FrozenConfigurationKind version) {
    return version == FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW || version == FrozenConfigurationKind.PROJECTED_SCOPED_USE_READING || version == FrozenConfigurationKind.SOURCE_BOUND_FIRST_LAYER_VALIDATION;
  }

  /** Authenticates scoped projection receipts against a persisted run and its frozen identity. */
  public static OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier(
      RunStoreHandle store, Path journalDirectory) {
    Map<ArtifactReference, OntologyFrozenSourceRouting.Metadata> verifiedMetadata = new java.util.concurrent.ConcurrentHashMap<>();
    return (checkpoint, basis, manifest, selection, outcomes) -> {
      AnalysisRunId runId = checkpoint.address().runId();
      var persisted = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, runId);
      AnalysisRunRequest request = persisted.request();
      if (persisted.analysisRun().lifecycleState() != org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || !basis.equals(request.selectedSourceBasis()) || request.ontologyInputs().scopeSelection() == null)
        throw invalid();
      OntologyRunInputs inputs = request.ontologyInputs();
      OntologyRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(store, runId)
          .orElseThrow(OntologyConfiguredRuntime::invalid).ontologyOutput();
      if (output == null || !basis.equals(output.sourceBasis())
          || !inputs.evidenceInput().step05Reference().equals(output.evidencePublication())
          || !inputs.manifestFingerprint().equals(output.manifestFingerprint())
          || !inputs.manifestFingerprint().equals(manifest.oldManifestFingerprint())
          || !(inputs.operation() == OntologyRunInputs.Operation.SINGLE
              ? output.kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE && checkpoint.equals(output.singleCheckpoint())
              : output.kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG && checkpoint.equals(output.catalogCheckpoint()))
          || !inputs.scopeSelection().receiptSha256().equals(selection.scopeReceiptSha256())
          || !inputs.selectedTaskRefs().stream().sorted().toList().equals(selection.finalTaskRefs())
          || !java.util.Objects.equals(inputs.scopeSelection().readingKind(), selection.readingKind())
          || !outcomes.stream().map(value -> value.taskRef()).toList().equals(selection.stageTaskRefs())) throw invalid();
      var metadata = verifiedMetadata.computeIfAbsent(inputs.modelExecutionConfigurationRef(),
          ref -> OntologyFrozenSourceRouting.read(journalDirectory, ref));
      if (!sameCanonical(metadata.sourceBasis(), sourceBasisNode(basis))) throw invalid();
      if (metadata.projection().isEmpty()) {
        for (var outcome : outcomes) {
          ObjectNode map = outcome.sourceMap();
          if (map != null && (map.has("projectionReceipt") || map.has("projectionReceiptSha256"))) throw invalid();
        }
        return;
      }
      var projection = metadata.projection().orElseThrow();
      ObjectNode selected = projection.selectedScope();
      ObjectNode identity = projection.identity();
      if (!inputs.operation().name().equals(text(selected, "operation"))
          || !strictSortedStrings(array(selected, "taskRefs")).equals(selection.finalTaskRefs())
          || !manifest.sourceKey().equals(text(identity, "sourceKey"))
          || !manifest.materialFingerprint().equals(text(identity, "materialFingerprint"))
          || !manifest.canonicalSha256().equals(text(identity, "useManifestSha256"))
          || !selection.scopeReceiptSha256().equals(text(identity, "scopeReceiptSha256"))) throw invalid();
      String phase = inputs.operation() == OntologyRunInputs.Operation.SINGLE
          ? "ontology-single-entry" : "ontology-entry-pair";
      var journal = new PrivateModelJobResultStore(journalDirectory, runId, phase);
      for (var published : outcomes) {
        ObjectNode map = published.sourceMap();
        if (map == null) {
          if (published.status() != org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) throw invalid();
          continue;
        }
        ObjectNode saved = journal.readOntologyOutcome(sha256(published.taskRef().getBytes(StandardCharsets.UTF_8)))
            .orElseThrow(OntologyConfiguredRuntime::invalid);
        var actual = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(saved);
        var reconstructed = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome.from(actual);
        if (!published.toJson().equals(reconstructed.toJson()) || !map.equals(reconstructed.sourceMap())) throw invalid();
        ObjectNode snapshot = actual.preparedSnapshot();
        if (snapshot == null) throw invalid();
        String encoded = text(object(snapshot, "request"), "untrustedInputBase64");
        byte[] bytes;
        try { bytes = java.util.Base64.getDecoder().decode(encoded); }
        catch (IllegalArgumentException malformed) { throw invalid(); }
        if (!java.util.Base64.getEncoder().encodeToString(bytes).equals(encoded)) throw invalid();
        JsonNode input = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
        if (!(input instanceof ObjectNode object)) throw invalid();
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.verifyScopedProjectionReceipt(
            manifest.task(published.taskRef()), object, map);
      }
    };
  }

  private record RefinementBase(
      SelectedSourceBasis sourceBasis,
      OntologyRunInputs baseInputs,
      ArtifactControls baseControls,
      CanonicalModuleArtifactStore refinementBaseModules,
      ObjectNode baseOutputPolicy,
      OntologyArtifactReader.OpenedRefinementBase opened) {
    private RefinementBase {
      sourceBasis = java.util.Objects.requireNonNull(sourceBasis, "refinement base source basis");
      baseInputs = java.util.Objects.requireNonNull(baseInputs, "refinement base inputs");
      baseControls = java.util.Objects.requireNonNull(baseControls, "refinement base controls");
      refinementBaseModules =
          java.util.Objects.requireNonNull(refinementBaseModules, "refinement base module store");
      baseOutputPolicy =
          java.util.Objects.requireNonNull(baseOutputPolicy, "refinement base output policy")
              .deepCopy();
      opened = java.util.Objects.requireNonNull(opened, "opened refinement base");
    }

    @Override
    public ObjectNode baseOutputPolicy() {
      return baseOutputPolicy.deepCopy();
    }
  }

  private record FrozenConfiguration(FrozenConfigurationKind kind, ObjectNode document) {
    private FrozenConfiguration {
      kind = java.util.Objects.requireNonNull(kind, "frozen configuration kind");
      document = java.util.Objects.requireNonNull(document, "frozen configuration");
    }

    @Override
    public ObjectNode document() {
      return document.deepCopy();
    }
  }

  private record FrontendPreparation(
      NodeFrontendSyntaxTool tool,
      List<OntologySourceSupport.FrontendDependency> dependencies,
      ObjectNode toolIdentity,
      ObjectNode locatorIdentity) {
    private FrontendPreparation {
      dependencies = List.copyOf(dependencies);
      toolIdentity = toolIdentity.deepCopy();
      locatorIdentity = locatorIdentity.deepCopy();
    }

    @Override
    public ObjectNode toolIdentity() {
      return toolIdentity.deepCopy();
    }

    @Override
    public ObjectNode locatorIdentity() {
      return locatorIdentity.deepCopy();
    }
  }

  /** Exact local Node adapter identity, built only after its saved v8 identity has been matched. */
  private record NodeToolPreparation(NodeFrontendSyntaxTool tool, ObjectNode identity) {
    private NodeToolPreparation {
      tool = java.util.Objects.requireNonNull(tool, "frontend Node tool");
      identity = java.util.Objects.requireNonNull(identity, "frontend tool identity").deepCopy();
    }

    @Override
    public ObjectNode identity() {
      return identity.deepCopy();
    }
  }

  private record ProviderExecutionIdentity(ObjectNode identity, Path realPath) {
    private ProviderExecutionIdentity {
      identity = identity.deepCopy();
      realPath = java.util.Objects.requireNonNull(realPath, "provider launcher real path");
    }

    @Override
    public ObjectNode identity() {
      return identity.deepCopy();
    }
  }

  private record FirstExecutionBinding(ObjectNode executionIdentity, boolean profileMatches) {
    private FirstExecutionBinding {
      executionIdentity =
          java.util.Objects.requireNonNull(executionIdentity, "first execution identity")
              .deepCopy();
    }

    @Override
    public ObjectNode executionIdentity() {
      return executionIdentity.deepCopy();
    }
  }

  private record PreparedSource(
      AnalysisStepPublicationReference publication,
      SourcePreparationReader reader,
      SelectedSourceBasis basis) {}

  private record PreparedEvidence(OntologyEvidenceCorpus corpus, OntologyTaskManifest manifest) {}

  private record ScopedPreparation(
      SelectedSourceBasis sourceBasis,
      OntologyEvidenceCorpus corpus,
      OntologyMaterialInput evidenceInput,
      ProgramGraphsReference navigationPublication,
      AnalysisStepPublicationReference persistencePublication,
      OntologyProfile profile,
      String manifestFingerprint,
      List<String> explicitOldTaskRefs) {
    private ScopedPreparation {
      explicitOldTaskRefs = List.copyOf(explicitOldTaskRefs);
    }
  }

  private record Prepared(
      OntologyRunInputs provisionalInputs,
      SelectedSourceBasis sourceBasis,
      OntologyEvidenceCorpus corpus,
      ArtifactControls outputControls,
      ObjectNode frozen,
      OntologyUseExecutionContext useExecutionContext,
      OntologyUseCheckpoint firstUseCheckpoint,
      OntologyRefinementExecutionContext refinementExecutionContext) {

    private Prepared {
      frozen = java.util.Objects.requireNonNull(frozen, "frozen configuration");
      if (useExecutionContext != null && refinementExecutionContext != null) {
        throw invalid();
      }
    }

    @Override
    public ObjectNode frozen() {
      return frozen.deepCopy();
    }

    private OntologyRunInputs inputs(ArtifactReference modelReference) {
      return new OntologyRunInputs(
          provisionalInputs.operation(),
          provisionalInputs.evidenceInput(),
          provisionalInputs.navigationPublication(),
          provisionalInputs.persistencePublication(),
          provisionalInputs.profile(),
          provisionalInputs.manifestFingerprint(),
          provisionalInputs.selectedTaskRefs(),
          provisionalInputs.firstRoundCheckpoint(),
          modelReference,
          provisionalInputs.scopeSelection());
    }
  }
}
