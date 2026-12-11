package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.Sha256Digest;

class OntologyFrozenCampaignBoundaryTest {
  @org.junit.jupiter.api.io.TempDir java.nio.file.Path root;
  private static final ObjectMapper JSON = new ObjectMapper();
  @Test void campaignVerificationReopensAnExactGrantWithoutReservingOrForking() throws Exception {
    root=root.toRealPath();
    var codec=new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(root,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"a".repeat(64)),"fixture");
    var prior=store.bindOntologyReadingBudget("b".repeat(64),java.util.List.of("entry:one"),495,8);
    var grant=JsonNodeFactory.instance.objectNode().put("schemaVersion","ontology-authorized-reading-campaign")
      .put("authorizationId","c".repeat(64)).put("journalRootSha256",hash(root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
      .put("sourceBasisSha256",prior.sourceBasisSha256()).put("priorCohortId",prior.cohortId())
      .put("priorSnapshotSha256",hash(codec.encodeCanonical(store.ontologyReadingBudget(prior)).copyToByteArray()))
      .put("maxNewStarts",407).put("maxConcurrency",6);
    grant.putArray("entryIds").add("entry:one");
    var bound=store.bindAuthorizedReadingCampaign(prior,grant);
    var campaign=JsonNodeFactory.instance.objectNode();campaign.set("authorization",grant);
    var parent=campaign.putObject("priorBudget").put("cohortId",prior.cohortId()).put("sourceBasisSha256",prior.sourceBasisSha256())
      .put("maxStarts",495).put("maxConcurrency",8);parent.putArray("entryIds").add("entry:one");
    var proof=new OntologyUseExecutionContext.ScopedReadingBudgetProof(root,bound.cohortId(),bound.sourceBasisSha256(),bound.entryIds(),407,6,6,"fixture");
    Method method=PersistedOntologyRunExecutor.class.getDeclaredMethod("verifyFrozenCampaign",JsonNode.class,java.nio.file.Path.class,OntologyUseExecutionContext.ScopedReadingBudgetProof.class);
    method.setAccessible(true);var before=store.ontologyReadingBudget(bound);
    method.invoke(null,campaign,root,proof);method.invoke(null,campaign,root,proof);
    assertThat(store.ontologyReadingBudget(bound)).isEqualTo(before);
    var drift=campaign.deepCopy();((com.fasterxml.jackson.databind.node.ObjectNode)drift.get("authorization")).put("maxConcurrency",8);
    assertThatThrownBy(()->method.invoke(null,drift,root,proof)).hasCauseInstanceOf(RuntimeException.class);
    assertThat(store.ontologyReadingBudget(bound).path("reservedStarts").asInt()).isZero();
  }

  @Test
  void historicalCampaignReopensAgainstItsOwnFrozenBudgetAndReceipt() throws Exception {
    root = root.toRealPath();
    var old = issuedCampaign(root, "1", "old", List.of("entry:old-a", "entry:old-b"));
    var current = issuedCampaign(root, "2", "current", List.of("entry:new-a", "entry:new-b"));
    assertThat(old.bound().cohortId()).isNotEqualTo(current.bound().cohortId());
    assertThat(old.bound().sourceBasisSha256()).isNotEqualTo(current.bound().sourceBasisSha256());

    ObjectNode before = old.store().ontologyReadingBudget(old.bound());
    ObjectNode currentBefore = current.store().ontologyReadingBudget(current.bound());
    Method verify = PersistedOntologyRunExecutor.class.getDeclaredMethod(
        "verifyPriorFrozenCampaign", JsonNode.class, JsonNode.class, JsonNode.class,
        JsonNode.class, java.nio.file.Path.class);
    verify.setAccessible(true);

    verifyPrior(verify, old);
    assertThat(old.store().ontologyReadingBudget(old.bound())).isEqualTo(before);
    assertThat(current.store().ontologyReadingBudget(current.bound())).isEqualTo(currentBefore);

    ObjectNode wrongParent = old.campaign().deepCopy();
    ((ObjectNode) wrongParent.path("priorBudget")).put("cohortId", current.prior().cohortId());
    assertPriorRejected(verify, old, wrongParent);

    ObjectNode wrongGrant = old.campaign().deepCopy();
    ((ObjectNode) wrongGrant.path("authorization")).put("sourceBasisSha256", current.bound().sourceBasisSha256());
    assertPriorRejected(verify, old, wrongGrant);

    ObjectNode wrongGrantScope = old.campaign().deepCopy();
    ((ObjectNode) wrongGrantScope.path("authorization")).putArray("entryIds").add("entry:foreign");
    assertPriorRejected(verify, old, wrongGrantScope);

    ObjectNode wrongCohort = old.frozenBudget().deepCopy();
    wrongCohort.put("cohortId", current.bound().cohortId());
    assertPriorRejected(verify, old.campaign(), wrongCohort, old.receipt(), old.basis(), root);

    ObjectNode wrongSource = old.frozenBudget().deepCopy();
    wrongSource.put("sourceBasisSha256", current.bound().sourceBasisSha256());
    assertPriorRejected(verify, old.campaign(), wrongSource, old.receipt(), old.basis(), root);

    ObjectNode wrongBudgetEntries = old.frozenBudget().deepCopy();
    wrongBudgetEntries.putArray("completeGeneratedEntryIds").add("entry:foreign");
    assertPriorRejected(verify, old.campaign(), wrongBudgetEntries, old.receipt(), old.basis(), root);

    ObjectNode wrongReceipt = old.receipt().deepCopy();
    wrongReceipt.putArray("entryIds").add("entry:foreign");
    assertPriorRejected(verify, old.campaign(), old.frozenBudget(), wrongReceipt, old.basis(), root);

    ObjectNode wrongStarts = old.frozenBudget().deepCopy();
    wrongStarts.put("maxStarts", old.bound().maxStarts() + 1);
    assertPriorRejected(verify, old.campaign(), wrongStarts, old.receipt(), old.basis(), root);

    ObjectNode wrongConcurrency = old.frozenBudget().deepCopy();
    wrongConcurrency.put("maxConcurrency", old.bound().maxConcurrency() + 1);
    assertPriorRejected(verify, old.campaign(), wrongConcurrency, old.receipt(), old.basis(), root);

    ObjectNode wrongGrantStarts = old.campaign().deepCopy();
    ((ObjectNode) wrongGrantStarts.path("authorization")).put("maxNewStarts", old.bound().maxStarts() + 1);
    assertPriorRejected(verify, old, wrongGrantStarts);

    ObjectNode wrongGrantConcurrency = old.campaign().deepCopy();
    ((ObjectNode) wrongGrantConcurrency.path("authorization")).put("maxConcurrency", old.bound().maxConcurrency() + 1);
    assertPriorRejected(verify, old, wrongGrantConcurrency);

    assertThat(old.store().ontologyReadingBudget(old.bound())).isEqualTo(before);
    assertThat(current.store().ontologyReadingBudget(current.bound())).isEqualTo(currentBefore);
  }

  private static CampaignFixture issuedCampaign(
      java.nio.file.Path journal, String runDigit, String label, List<String> entryIds) throws Exception {
    var codec = new CanonicalJsonCodec();
    ObjectNode basis = JSON.createObjectNode().put("fixtureBasis", label);
    String sourceBasisSha = hash(codec.encodeCanonical(basis).copyToByteArray());
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(
        journal,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse(
            "analysis-run:" + String.valueOf(runDigit).repeat(64)),
        "historical-campaign-fixture");
    var prior = store.bindOntologyReadingBudget(sourceBasisSha, entryIds, 495, 8);
    ObjectNode grant = JSON.createObjectNode()
        .put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", ("a" + runDigit).repeat(32))
        .put("journalRootSha256", hash(journal.toString().getBytes(StandardCharsets.UTF_8)))
        .put("sourceBasisSha256", prior.sourceBasisSha256())
        .put("priorCohortId", prior.cohortId())
        .put("priorSnapshotSha256", hash(codec.encodeCanonical(store.ontologyReadingBudget(prior)).copyToByteArray()))
        .put("maxNewStarts", 407)
        .put("maxConcurrency", 6);
    entryIds.forEach(grant.putArray("entryIds")::add);
    var bound = store.bindAuthorizedReadingCampaign(prior, grant);

    ObjectNode campaign = JSON.createObjectNode();
    ObjectNode priorWire = campaign.putObject("priorBudget")
        .put("cohortId", prior.cohortId())
        .put("sourceBasisSha256", prior.sourceBasisSha256())
        .put("maxStarts", prior.maxStarts())
        .put("maxConcurrency", prior.maxConcurrency());
    entryIds.forEach(priorWire.putArray("entryIds")::add);
    campaign.set("authorization", grant.deepCopy());

    ObjectNode budget = JSON.createObjectNode()
        .put("maxStarts", bound.maxStarts())
        .put("maxConcurrency", bound.maxConcurrency())
        .put("quotaScope", "fixture-quota-" + label)
        .put("cohortId", bound.cohortId())
        .put("sourceBasisSha256", bound.sourceBasisSha256())
        .put("cohortMaxConcurrency", bound.maxConcurrency());
    bound.entryIds().forEach(budget.putArray("completeGeneratedEntryIds")::add);
    ObjectNode receipt = JSON.createObjectNode();
    bound.entryIds().forEach(receipt.putArray("entryIds")::add);
    return new CampaignFixture(journal, store, prior, bound, campaign, budget, receipt, basis);
  }

  private static void verifyPrior(
      Method verify, CampaignFixture fixture) throws Exception {
    invokePrior(verify, fixture.campaign(), fixture.frozenBudget(), fixture.receipt(), fixture.basis(),
        fixture.journal());
  }

  private static void assertPriorRejected(
      Method verify, CampaignFixture fixture, ObjectNode campaign) {
    assertPriorRejected(verify, campaign, fixture.frozenBudget(), fixture.receipt(), fixture.basis(),
        fixture.journal());
  }

  private static void assertPriorRejected(
      Method verify, ObjectNode campaign, ObjectNode budget, ObjectNode receipt,
      ObjectNode basis, java.nio.file.Path journal) {
    assertThatThrownBy(() -> invokePrior(verify, campaign, budget, receipt, basis, journal))
        .isInstanceOf(RuntimeException.class);
  }

  private static void invokePrior(
      Method verify, ObjectNode campaign, ObjectNode budget, ObjectNode receipt,
      ObjectNode basis, java.nio.file.Path journal) throws Exception {
    try {
      verify.invoke(null, campaign, budget, receipt, basis, journal);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      throw failure;
    }
  }

  private record CampaignFixture(
      java.nio.file.Path journal,
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore store,
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding prior,
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding bound,
      ObjectNode campaign, ObjectNode frozenBudget, ObjectNode receipt, ObjectNode basis) {}
  private static String hash(byte[] value) throws Exception {return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value));}
  @Test void bothStreamingConsumersRecognizeOnlyTheExactNewConfigurationFamilies() throws Exception {
    Method method=PersistedOntologyRunExecutor.class.getDeclaredMethod("usesSourceValidatedUseConfiguration",String.class);
    method.setAccessible(true);
    assertThat(method.invoke(null,OntologyUsePublicationContract.AUTHORIZED_EXECUTION_CONFIGURATION)).isEqualTo(true);
    assertThat(method.invoke(null,OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION)).isEqualTo(true);
    assertThat(method.invoke(null,"unregistered-family")).isEqualTo(false);
  }
  @Test void sourceWitnessAndCampaignAreClosedExtensionsRatherThanGenericOptionalFields() throws Exception {
    Method method;
    try {method=PersistedOntologyRunExecutor.class.getDeclaredMethod("frozenUseFields",String.class,boolean.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Exact frozen extension fields are not shared by both consumers",missing);}
    method.setAccessible(true);
    Set<?> old=(Set<?>)method.invoke(null,"model-job-execution-config-v38",false);
    assertThat(old.contains("readingCampaign")).isFalse();assertThat(old.contains("savedFrontendProjection")).isFalse();
    Set<?> saved=(Set<?>)method.invoke(null,OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION,true);
    assertThat(saved.containsAll(Set.of("readingCampaign","savedFrontendProjection","firstLayerRules"))).isTrue();
    Set<?> savedPreparation=(Set<?>)method.invoke(null,OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION,false);
    assertThat(savedPreparation.contains("savedFrontendProjection")).isTrue();assertThat(savedPreparation.contains("readingCampaign")).isFalse();
    assertThatThrownBy(()->method.invoke(null,"model-job-execution-config-v38",true)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->method.invoke(null,OntologyUsePublicationContract.AUTHORIZED_EXECUTION_CONFIGURATION,false)).hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void sourceWitnessMustEqualIndependentlyReopenedCorpusAndCannotBeAddedToLegacy() throws Exception {
    Method method;
    try {method=PersistedOntologyRunExecutor.class.getDeclaredMethod("verifyFrozenFrontendWitness",String.class,JsonNode.class,JsonNode.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Executor has no source witness comparison",missing);}
    method.setAccessible(true);
    var witness=JsonNodeFactory.instance.objectNode().put("source","source-a");
    method.invoke(null,OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION,witness,witness.deepCopy());
    assertThatThrownBy(()->method.invoke(null,OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION,witness,witness.deepCopy().put("source","other"))).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->method.invoke(null,"model-job-execution-config-v38",witness,witness)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->method.invoke(null,OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION,null,witness)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void frozenExecutorRejectsReadingProjectionInsideTheOldSharedFormat() throws Exception {
    verifyFrozenProjection(OntologyUsePublicationContract.SHARED_EXECUTION_CONFIGURATION,
        OntologyRequestFactory.SCOPED_PROJECTION_V1);
    verifyFrozenProjection(OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION,
        OntologyRequestFactory.SCOPED_READING_PROJECTION);
    assertThatThrownBy(() -> verifyFrozenProjection(
        OntologyUsePublicationContract.SHARED_EXECUTION_CONFIGURATION,
        OntologyRequestFactory.SCOPED_READING_PROJECTION))
        .hasCauseInstanceOf(IllegalArgumentException.class)
        .hasRootCauseMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
  }

  @Test
  void frozenExecutorRejectsLegacyProjectionInsideTheSeparatedFormat() throws Exception {
    verifyFrozenProjection(OntologyUsePublicationContract.SHARED_EXECUTION_CONFIGURATION,
        OntologyRequestFactory.SCOPED_PROJECTION_V1);
    verifyFrozenProjection(OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION,
        OntologyRequestFactory.SCOPED_READING_PROJECTION);
    assertThatThrownBy(() -> verifyFrozenProjection(
        OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION,
        OntologyRequestFactory.SCOPED_PROJECTION_V1))
        .hasCauseInstanceOf(IllegalArgumentException.class)
        .hasRootCauseMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
  }

  @Test
  void predecessorSharedReferenceMustMatchItsExactFrozenPhysicalFamily() throws Exception {
    Method verify;
    try {
      verify = PersistedOntologyRunExecutor.class.getDeclaredMethod("verifySharedFrozenManifestReference",
          java.nio.file.Path.class, ObjectNode.class, UseTaskManifest.class, String.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("predecessor shared reference has no exact frozen-format binding", missing);
    }
    root = root.toRealPath();
    Class<?> fixtureType = Class.forName(
        "org.sourceanalysis.app.adapter.cli.OntologySharedBodyFrozenConfigurationTest");
    UseTaskManifest bodyOnly = (UseTaskManifest) invoke(fixtureType.getDeclaredMethod("fixture"), null);
    UseTaskManifest materials = (UseTaskManifest) invoke(
        UseTaskManifest.class.getMethod("asSharedMaterials"), bodyOnly);
    ObjectNode oldReference = persistSharedReference(bodyOnly, "ontology-use-shared-manifest-reference");
    ObjectNode newReference = persistSharedReference(materials, "ontology-use-shared-materials-manifest-reference");
    assertThat(invoke(verify, null, root, oldReference, bodyOnly,
        OntologyUsePublicationContract.SHARED_EXECUTION_CONFIGURATION)).isEqualTo(bodyOnly.canonicalSha256());
    assertThat(invoke(verify, null, root, newReference, bodyOnly,
        OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION)).isEqualTo(bodyOnly.canonicalSha256());
    assertThatThrownBy(() -> invoke(verify, null, root, newReference, bodyOnly,
        OntologyUsePublicationContract.SHARED_EXECUTION_CONFIGURATION))
        .hasCauseInstanceOf(IllegalArgumentException.class).hasRootCauseMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    assertThatThrownBy(() -> invoke(verify, null, root, oldReference, bodyOnly,
        OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION))
        .hasCauseInstanceOf(IllegalArgumentException.class).hasRootCauseMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
  }

  private ObjectNode persistSharedReference(UseTaskManifest manifest, String referenceSchema) throws Exception {
    var file = Files.createDirectories(root.resolve("ontology-configurations"))
        .resolve(manifest.storageSha256() + ".use-task-manifest.json");
    try (var output = Files.newOutputStream(file)) { manifest.writeStorageCanonical(output); }
    byte[] stored = Files.readAllBytes(file);
    assertThat(hash(stored)).isEqualTo(manifest.storageSha256());
    UseTaskManifest reopened = UseTaskManifest.reopen(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(stored));
    assertThat(reopened.storageSchemaVersion()).isEqualTo(manifest.storageSchemaVersion());
    assertThat(reopened.canonicalSha256()).isEqualTo(manifest.canonicalSha256());
    return JsonNodeFactory.instance.objectNode().put("schemaVersion", referenceSchema)
        .put("storageSha256", manifest.storageSha256()).put("sourceKey", manifest.sourceKey())
        .put("logicalSha256", manifest.canonicalSha256()).put("materialFingerprint", manifest.materialFingerprint());
  }

  /** Exercises the existing streaming boundary; placeholders here do not claim source authority. */
  private void verifyFrozenProjection(String schema, String projection) throws Exception {
    root = root.toRealPath();
    var proof = new OntologyUseExecutionContext.ScopedReadingBudgetProof(
        root, "a".repeat(64), "b".repeat(64), List.of("entry:one"), 407, 6, 6, "fixture");
    Class<?> fixtures = Class.forName(
        "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTestFixture");
    Object fixture = invoke(fixtures.getDeclaredMethod("p03Scoped"), null);
    OntologyEvidenceCorpus corpus = (OntologyEvidenceCorpus) invoke(
        fixture.getClass().getDeclaredMethod("corpus"), fixture);
    OntologyUseMaterials materials = (OntologyUseMaterials) invoke(
        fixture.getClass().getDeclaredMethod("materials"), fixture);
    Class<?> plannerTest = Class.forName(
        "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTaskPlannerTest");
    OntologyProfile profile = (OntologyProfile) invoke(plannerTest.getDeclaredMethod("profile"), null);
    UseTaskManifest manifest = OntologyTaskPlanner.planUses(corpus, materials, profile);
    var selection = OntologyTaskPlanner.selectFrontendUses(materials, manifest, Set.copyOf(corpus.entryIds()));
    List<String> refs = selection.taskRefs().stream().sorted().toList();
    var binding = new OntologyUseExecutionContext.ScopedBinding(selection, List.of(), refs,
        OntologyUseKind.LOCAL, hash(new CanonicalJsonCodec().encodeCanonical(selection.receipt()).copyToByteArray()), proof, List.of(),
        "ontology-use-reference-v3-corroboration-v2", projection,
        OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2, true);
    ObjectNode identity = JsonNodeFactory.instance.objectNode()
        .put("providerBindingKey", "fixture-provider").put("quotaScope", "fixture")
        .put("launcherSha256", "e".repeat(64)).put("serviceTier", "default");
    identity.putObject("runtimeIdentity").put("upstreamProvider", "codex_subscription")
        .put("model", "fixture-model").put("reasoningEffort", "xhigh").put("sandbox", "read-only");
    var context = new OntologyUseExecutionContext(corpus, materials, manifest,
        refs.stream().map(manifest::task).toList(),
        JsonNodeFactory.instance.objectNode().put("fixture", true), identity, identity, null, binding);
    ObjectNode frozen = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
    frozen.putObject("normalizedConfig").putObject("paths").put("journalDirectory", root.toString());
    for (String field : List.of("profile", "sourceBasis", "upstreamRefs", "selectedScope", "manifest",
        "outputControls", "modelSettings", "useExecution")) frozen.putObject(field);
    frozen.putNull("refinementExecution");
    frozen.putObject("modelEvidenceProjection").put("ruleVersion", projection);
    frozen.putObject("firstLayerRules").put("materialProjection", OntologyRequestFactory.FIRST_LAYER_MATERIAL_V2)
        .put("validationPolicy", OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    ObjectNode orchestration = frozen.putObject("orchestration");
    for (String field : List.of("scope", "readingKind", "prerequisiteRuns", "identity"))
      orchestration.putObject(field);
    orchestration.put("modelProtocol", "urn:sourceanalysis:ontology-local-response-v1");
    ObjectNode budget = orchestration.putObject("budget").put("cohortId", proof.cohortId())
        .put("sourceBasisSha256", proof.sourceBasisSha256()).put("maxStarts", proof.maxStarts())
        .put("maxConcurrency", proof.maxConcurrency()).put("cohortMaxConcurrency", proof.cohortMaxConcurrency())
        .put("quotaScope", proof.quotaScope());
    proof.completeGeneratedEntryIds().forEach(budget.putArray("completeGeneratedEntryIds")::add);
    byte[] bytes = new CanonicalJsonCodec().encodeCanonical(frozen).copyToByteArray();
    String sha = hash(bytes);
    Files.write(Files.createDirectories(root.resolve("ontology-configurations")).resolve(sha + ".json"), bytes);
    var reference = new ArtifactReference(ArtifactId.parse("model-job-execution-config:" + sha), Sha256Digest.parse(sha));
    Class<?> inputFixture = Class.forName(
        "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyT09T11Fixture");
    var materialInput = (OntologyMaterialInput) invoke(inputFixture.getDeclaredMethod("materialInput"), null);
    var inputs = new OntologyRunInputs(OntologyRunInputs.Operation.SINGLE, materialInput, null, null,
        profile, manifest.oldManifestFingerprint(), Set.copyOf(refs), null, reference);
    Method verify = PersistedOntologyRunExecutor.class.getDeclaredMethod("verifyFrozenScopedBudget",
        OntologyRunInputs.class, OntologyUseExecutionContext.ScopedReadingBudgetProof.class,
        List.class, OntologyUseExecutionContext.class);
    invoke(verify, null, inputs, proof, List.of(), context);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    method.setAccessible(true);
    return method.invoke(target, arguments);
  }
}
