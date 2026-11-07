package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;

/** Direct Store coverage for a receipt-valid B-v4 owner reconstruction failure. */
class OntologyScopedBindingPublicationIntegrityTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String REFERENCE_PROTOCOL =
      "urn:sourceanalysis:ontology-reference-response-v2";
  private static final String REFERENCE_CORROBORATION_V1 =
      "ontology-use-reference-v3-corroboration-v1";
  private static final String REFERENCE_CORROBORATION_V2 =
      "ontology-use-reference-v3-corroboration-v2";
  private static final String BUSINESS_PROTOCOL =
      "urn:sourceanalysis:ontology-business-binding-response-v2";

  @TempDir Path temporaryDirectory;

  @Test
  void freshStoreReaderRejectsReceiptValidBusinessOwnerSwap() throws Exception {
    Path root = temporaryDirectory.resolve("source-selection-business-integrity");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);
    var policies = OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    OntologyP09StorageFixture.Step05 step05;
    OntologyScopedReferencePersistenceTest.ScopedCase scoped;
    ModulePublicationReference businessCheckpoint;
    String targetBusinessTaskRef = null;
    String targetBindingKey = null;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      scoped =
          OntologyScopedReferencePersistenceTest.prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
              root, journal, modules, steps, controls, policies);
      step05 = scoped.step05();
      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      OntologyRunInputs.PrerequisiteRun localPrior =
          prerequisiteRun(scoped, scoped.localCheckpoint(), scoped.localTaskRefs());
      String scopeHash = canonicalSha256(scoped.selection().receipt());
      String finalHash = canonicalSha256(stringArray(scoped.finalTaskRefs()));

      List<String> computationRefs =
          scoped.finalTaskRefs().stream()
              .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.COMPUTATION)
              .sorted()
              .toList();
      List<String> referenceRefs = scoped.referenceTaskRefs().stream().sorted().toList();
      List<String> businessRefs =
          scoped.finalTaskRefs().stream()
              .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.BUSINESS_BINDING)
              .sorted()
              .toList();
      assertThat(computationRefs).as("actual selected C tasks").isNotEmpty();
      assertThat(referenceRefs).as("actual selected R tasks").isNotEmpty();
      assertThat(businessRefs).as("actual selected B tasks").isNotEmpty();
      assertThat(computationRefs)
          .allSatisfy(
              ref ->
                  assertThat(scoped.manifest().task(ref).dependencyTaskRefs())
                      .as("selected C task must be dependency-free: " + ref)
                      .isEmpty());

      Map<String, PreparedOntologyUseRequest> preparedComputations = new LinkedHashMap<>();
      OntologyRequestFactory factory = new OntologyRequestFactory();
      for (String computationRef : computationRefs) {
        preparedComputations.put(
            computationRef,
            factory.prepareScopedComputationUse(
                scoped.manifest(),
                computationRef,
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                profile,
                OntologyUsePersistenceP09Test.actualIdentity(),
                scopeHash,
                finalHash,
                OntologyUseKind.COMPUTATION,
                "urn:sourceanalysis:ontology-computation-response-v1"));
      }
      Path computationJournal = Files.createDirectories(journal.resolve("computation-scoped"));
      OntologyUseRoundResultSet computationResults =
          new OntologyTaskExecutor(
                  OntologyUsePersistenceP09Test.config(
                      computationJournal,
                      new ComputationProvider(preparedComputations),
                      run("computation-scoped"),
                      profile))
              .executeUses(new ArrayList<>(preparedComputations.values()), "ontologyEntryPair");
      assertThat(computationResults.outcomes())
          .extracting(OntologyUseJobOutcome::taskRef)
          .containsExactlyElementsOf(computationRefs);
      assertThat(computationResults.outcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.COMPUTATION);
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
              });
      ModulePublicationReference computationCheckpoint =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .publishScopedComputation(
                  run("computation-scoped-catalog"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().materials(),
                  computationResults,
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  OntologyUseKind.COMPUTATION,
                  profile,
                  preparedComputations)
              .checkpoint();
      var reopenedComputation =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedComputation(computationCheckpoint, step05.sourceBasis());
      assertThat(reopenedComputation.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      assertThat(reopenedComputation.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(computationRefs);
      assertThat(reopenedComputation.publishedOutcomes())
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
      assertThat(reopenedComputation.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(computationRefs);
      Map<String, OntologyUsePrerequisites.Snapshot> publishedSnapshots =
          new LinkedHashMap<>(scoped.localSnapshots());
      reopenedComputation.publishedOutcomes().forEach(
          outcome -> {
            OntologyUsePrerequisites.Snapshot computationSnapshot = snapshot(outcome);
            assertThat(computationSnapshot).isNotNull();
            publishedSnapshots.put(outcome.taskRef(), computationSnapshot);
          });
      OntologyRunInputs.PrerequisiteRun computationPrior =
          prerequisiteRun(scoped, computationCheckpoint, computationRefs);

      Map<String, PreparedOntologyUseRequest> preparedReferences = new LinkedHashMap<>();
      Map<String, OntologyUsePrerequisites> referencePrerequisites = new LinkedHashMap<>();
      for (String ref : referenceRefs) {
        OntologyUsePrerequisites prerequisites = localPrerequisites(scoped, ref);
        referencePrerequisites.put(ref, prerequisites);
        preparedReferences.put(
            ref,
            factory.prepareScopedRelationUse(
                scoped.manifest(),
                ref,
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                prerequisites,
                profile,
                OntologyUsePersistenceP09Test.actualIdentity(),
                scopeHash,
                finalHash,
                OntologyUseKind.REFERENCE,
                REFERENCE_PROTOCOL,
                List.of(localPrior)));
      }
      OntologyUseRoundResultSet referenceResults =
          new OntologyTaskExecutor(
                  OntologyUsePersistenceP09Test.config(
                      Files.createDirectories(journal.resolve("reference-scoped")),
                      new OntologyScopedReferencePersistenceTest.ReferenceProvider(preparedReferences),
                      run("reference-scoped"),
                      profile))
              .executeUses(new ArrayList<>(preparedReferences.values()), "ontologyEntryPair");
      assertThat(referenceResults.outcomes())
          .extracting(OntologyUseJobOutcome::taskRef)
          .containsExactlyElementsOf(referenceRefs);
      assertThat(referenceResults.outcomes())
          .allSatisfy(outcome -> assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));

      Map<String, OntologyUsePrerequisites> referencePrerequisitesByTask =
          new LinkedHashMap<>(referencePrerequisites);
      ModulePublicationReference referenceCheckpoint =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .publishScopedCatalog(
                  run("reference-scoped-catalog"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  referenceResults,
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  OntologyUseKind.REFERENCE,
                  profile,
                  preparedReferences,
                  referencePrerequisitesByTask,
                  List.of(localPrior))
              .checkpoint();
      OntologyScopedCatalogCheckpoint reopenedReference =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedCatalog(referenceCheckpoint, step05.sourceBasis());
      assertThat(reopenedReference.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      assertThat(reopenedReference.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(referenceRefs);

      Map<String, OntologyUsePublishedOutcome> referenceByRef = new LinkedHashMap<>();
      reopenedReference.publishedOutcomes().forEach(
          outcome -> {
            referenceByRef.put(outcome.taskRef(), outcome);
            OntologyUsePrerequisites.Snapshot referenceSnapshot = snapshot(outcome);
            assertThat(referenceSnapshot).isNotNull();
            publishedSnapshots.put(outcome.taskRef(), referenceSnapshot);
          });
      OntologyRunInputs.PrerequisiteRun referencePrior =
          prerequisiteRun(
              scoped,
              referenceCheckpoint,
              reopenedReference.publishedOutcomes().stream()
                  .map(OntologyUsePublishedOutcome::taskRef)
                  .sorted()
                  .toList());
      List<OntologyRunInputs.PrerequisiteRun> businessPriors =
          List.of(localPrior, referencePrior, computationPrior).stream()
              .sorted(Comparator.comparing(OntologyRunInputs.PrerequisiteRun::referenceKey))
              .toList();
      Map<String, PreparedOntologyUseRequest> preparedBusinesses = new LinkedHashMap<>();
      Map<String, OntologyUsePrerequisites> businessPrerequisitesByTask = new LinkedHashMap<>();
      for (String businessRef : businessRefs) {
        UseTaskManifest.Task businessTask = scoped.manifest().task(businessRef);
        assertThat(scoped.finalTaskRefs()).containsAll(businessTask.dependencyTaskRefs());
        assertThat(businessTask.dependencyTaskRefs())
            .doesNotHaveDuplicates()
            .allSatisfy(
                dependencyRef -> {
                  UseTaskManifest.Task dependency = scoped.manifest().task(dependencyRef);
                  assertThat(dependency.kind())
                      .as("B dependency must be actual L/R/C: " + dependencyRef)
                      .isIn(
                          OntologyUseKind.LOCAL,
                          OntologyUseKind.REFERENCE,
                          OntologyUseKind.COMPUTATION);
                  assertThat(publishedSnapshots.get(dependencyRef))
                      .as("B dependency must have a verified published snapshot: " + dependencyRef)
                      .isNotNull();
                  assertThat(publishedSnapshots.get(dependencyRef).taskRef())
                      .isEqualTo(dependencyRef);
                });
        List<OntologyUsePrerequisites.Snapshot> businessSnapshots =
            businessTask.dependencyTaskRefs().stream().map(publishedSnapshots::get).toList();
        assertThat(businessSnapshots).doesNotContainNull();
        List<OntologyUsePublishedOutcome> publishedReferences =
            businessTask.dependencyTaskRefs().stream()
                .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.REFERENCE)
                .map(referenceByRef::get)
                .toList();
        assertThat(publishedReferences).doesNotContainNull();
        OntologyUsePrerequisites businessPrerequisites =
            OntologyUsePrerequisites.withPublishedReferenceEndpointProofs(
                businessSnapshots, publishedReferences);
        businessPrerequisitesByTask.put(businessRef, businessPrerequisites);
        preparedBusinesses.put(
            businessRef,
            factory.prepareScopedRelationUse(
                scoped.manifest(),
                businessRef,
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                businessPrerequisites,
                profile,
                OntologyUsePersistenceP09Test.actualIdentity(),
                scopeHash,
                finalHash,
                OntologyUseKind.BUSINESS_BINDING,
                BUSINESS_PROTOCOL,
                businessPriors));
      }
      OntologyUseRoundResultSet businessResults =
          new OntologyTaskExecutor(
                  OntologyUsePersistenceP09Test.config(
                      Files.createDirectories(journal.resolve("business-scoped")),
                      new BusinessProvider(preparedBusinesses),
                      run("business-scoped"),
                      profile))
              .executeUses(new ArrayList<>(preparedBusinesses.values()), "ontologyEntryPair");
      assertThat(businessResults.outcomes())
          .extracting(OntologyUseJobOutcome::taskRef)
          .containsExactlyElementsOf(businessRefs);
      assertThat(businessResults.outcomes())
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));

      businessCheckpoint =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .publishScopedCatalog(
                  run("business-scoped-catalog"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  businessResults,
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  OntologyUseKind.BUSINESS_BINDING,
                  profile,
                  preparedBusinesses,
                  businessPrerequisitesByTask,
                  businessPriors)
              .checkpoint();
      OntologyScopedCatalogCheckpoint reopenedBusiness =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedCatalog(businessCheckpoint, step05.sourceBasis());
      assertThat(reopenedBusiness.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      assertThat(reopenedBusiness.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(businessRefs);
      assertThat(reopenedBusiness.verifiedPayloads()).hasSize(5);
      List<OntologyUsePublishedOutcome> sourceBusinessOutcomes =
          reopenedBusiness.publishedOutcomes().stream()
              .filter(
                  outcome ->
                      "SOURCE_SELECTION".equals(
                          scoped
                              .manifest()
                              .task(outcome.taskRef())
                              .recipe()
                              .path("kindVariant")
                              .asText()))
              .filter(
                  outcome ->
                      outcome.sourceMap() != null
                          && outcome.sourceMap().path("availableBindings").isObject()
                          && !outcome.sourceMap().path("availableBindings").isEmpty())
              .toList();
      assertThat(sourceBusinessOutcomes)
          .as("actual SOURCE B publication with available bindings")
          .isNotEmpty();

      List<SourceBindingCandidate> distinctOwnerCandidates = new ArrayList<>();
      List<String> publishedSourceBindingKeys = new ArrayList<>();
      sourceBusinessOutcomes.stream()
          .sorted(Comparator.comparing(OntologyUsePublishedOutcome::taskRef))
          .forEach(
              outcome -> {
                List<String> bindingKeys = new ArrayList<>();
                outcome
                    .sourceMap()
                    .path("availableBindings")
                    .fieldNames()
                    .forEachRemaining(bindingKeys::add);
                bindingKeys.sort(Comparator.naturalOrder());
                for (String bindingKey : bindingKeys) {
                  publishedSourceBindingKeys.add(outcome.taskRef() + "#" + bindingKey);
                  JsonNode owners =
                      outcome.sourceMap().path("availableBindings").path(bindingKey).path("owners");
                  if (owners.path("SOURCE").isObject()
                      && owners.path("CURRENT").isObject()
                      && !owners.path("SOURCE").equals(owners.path("CURRENT"))) {
                    distinctOwnerCandidates.add(
                        new SourceBindingCandidate(outcome.taskRef(), bindingKey));
                  }
                }
              });
      assertThat(distinctOwnerCandidates)
          .as(
              "fixture premise: distinct SOURCE/CURRENT owner pair required; sourceB=%d, bindings=%d, keys=%s, distinct=%d",
              sourceBusinessOutcomes.size(),
              publishedSourceBindingKeys.size(),
              publishedSourceBindingKeys,
              distinctOwnerCandidates.size())
          .isNotEmpty();
      SourceBindingCandidate target = distinctOwnerCandidates.get(0);
      targetBusinessTaskRef = target.businessTaskRef();
      targetBindingKey = target.bindingKey();
      OntologyUsePublishedOutcome targetBusiness =
          sourceBusinessOutcomes.stream()
              .filter(outcome -> target.businessTaskRef().equals(outcome.taskRef()))
              .findFirst()
              .orElseThrow(
                  () ->
                      new AssertionError(
                          "selected SOURCE B outcome was not among actual published outcomes: "
                              + target.businessTaskRef()));
      String targetReferenceTaskRef =
          targetBusiness.sourceMap().path("useFirstReferenceOrigins").fieldNames().next();
      assertThat(targetReferenceTaskRef).isNotBlank();
      assertThat(referenceByRef).containsKey(targetReferenceTaskRef);
      JsonNode targetOwners =
          targetBusiness.sourceMap().path("availableBindings").path(targetBindingKey).path("owners");
      assertThat(targetOwners.path("SOURCE").isObject()).isTrue();
      assertThat(targetOwners.path("CURRENT").isObject()).isTrue();
      assertThat(targetOwners.path("SOURCE")).isNotEqualTo(targetOwners.path("CURRENT"));
      assertActualReferenceOrigin(
          targetBusiness,
          referenceByRef.get(targetReferenceTaskRef),
          targetReferenceTaskRef);
    }

    AlteredPublication altered;
    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      var reopenedPolicies = OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, reopenedPolicies);
      ReopenedModulePublication original = modules.reopen(businessCheckpoint);
      altered =
          installSwappedBusinessOwnerPublication(
              original, modules, targetBusinessTaskRef, targetBindingKey);
      assertThat(altered.reference()).isNotEqualTo(businessCheckpoint);
      ReopenedModulePublication reopened = modules.reopen(altered.reference());
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v4");
      assertThat(reopened.payloads()).hasSize(5);
      assertThat(altered.sourceMapSha256()).isEqualTo(sha256(altered.sourceMap()));
      assertThat(altered.sourceMap().path("useFirstReferenceOrigins").path(altered.referenceTaskRef()))
          .isEqualTo(altered.originalReferenceOrigin());
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      var reopenedPolicies = OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, reopenedPolicies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, reopenedPolicies);
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenScopedCatalog(altered.reference(), step05.sourceBasis()))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void scopedPublisherRejectsV2PreparedPacketUnderFrozenV1ProtocolBeforePhysicalRecheck()
      throws Exception {
    Path root = temporaryDirectory.resolve("crossed-reference-protocol-publisher");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);
    var policies = OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyScopedReferencePersistenceTest.ScopedCase scoped =
          OntologyScopedReferencePersistenceTest
              .prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
                  root, journal, modules, steps, controls, policies);
      OntologyUseTaskPlannerTest.Fixture fixture = scoped.scenario().fixture();
      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      String targetRef = scoped.referenceTaskRefs().stream().sorted().findFirst().orElseThrow();
      OntologyUsePrerequisites prerequisites = localPrerequisites(scoped, targetRef);
      OntologyRunInputs.PrerequisiteRun localPrior =
          prerequisiteRun(scoped, scoped.localCheckpoint(), scoped.localTaskRefs());
      String scopeHash = canonicalSha256(scoped.selection().receipt());
      String finalHash = canonicalSha256(stringArray(scoped.finalTaskRefs()));
      PreparedOntologyUseRequest v2Prepared =
          new OntologyRequestFactory()
              .prepareScopedRelationUse(
                  scoped.manifest(),
                  targetRef,
                  fixture.corpus(),
                  fixture.materials(),
                  prerequisites,
                  profile,
                  OntologyUsePersistenceP09Test.actualIdentity(),
                  scopeHash,
                  finalHash,
                  OntologyUseKind.REFERENCE,
                  REFERENCE_CORROBORATION_V2,
                  List.of(localPrior));
      assertThat(v2Prepared.packet().input().path("schemaVersion").asText())
          .isEqualTo("ontology-use-input-v4");
      assertThat(v2Prepared.packet().sourceMap().at("/referencePriorCorroboration/schemaVersion").asText())
          .isEqualTo("ontology-reference-prior-corroboration-v2");

      OntologyUseRoundResultSet result =
          new OntologyUseRoundResultSet(
              List.of(
                  OntologyUseJobOutcome.blocked(
                      targetRef,
                      OntologyUseKind.REFERENCE,
                      "ontologyEntryPair",
                      "PROTOCOL_BINDING_NEGATIVE_CONTROL")));
      OntologyCatalogPublisher publisher =
          new OntologyCatalogPublisher(modules, steps, modules, controls);
      assertThatThrownBy(
              () ->
                  publishScopedCatalogWithExpectedProtocol(
                      publisher,
                      run("crossed-reference-protocol"),
                      controls,
                      scoped.step05().stepReference(),
                      scoped.step05().sourceBasis(),
                      scoped.manifest(),
                      fixture.corpus(),
                      fixture.materials(),
                      result,
                      scoped.selection(),
                      List.of(),
                      scoped.finalTaskRefs(),
                      OntologyUseKind.REFERENCE,
                      profile,
                      Map.of(targetRef, v2Prepared),
                      Map.of(targetRef, prerequisites),
                      List.of(localPrior),
                      List.of(targetRef),
                      null,
                      REFERENCE_CORROBORATION_V1))
          .as("Publisher must compare the frozen outer protocol before source-proof replay")
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void freshStoreReaderRejectsReceiptValidReferenceAliasAndBusinessOwnerSwap()
      throws Exception {
    Path root = temporaryDirectory.resolve("source-selection-reference-alias-integrity");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);
    CanonicalArtifactPolicyRegistry policies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    OntologyScopedReferencePersistenceTest.ScopedCase scoped;
    AuthenticScopedPublication authentic;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyScopedRelationRequestTest.ReferenceCase sameLocal =
          OntologyScopedCatalogOwnershipTest.sameLocalReferenceCase();
      scoped =
          OntologyScopedReferencePersistenceTest
              .prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
                  root, journal, modules, steps, controls, policies, sameLocal);
      authentic = publishAuthenticScoped(root, journal, modules, steps, controls, policies, scoped);
    }

    AliasSwapTarget target = findSameLocalAliasSwapTarget(scoped, authentic);
    AlteredPublication forgedReference;
    AlteredPublication forgedBusiness;
    OntologyRunInputs.PrerequisiteRun replacementReferencePrior;

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      ReopenedModulePublication originalReference = modules.reopen(authentic.referenceCheckpoint());
      forgedReference =
          installSwappedReferenceAliasPublication(originalReference, modules, target);
      replacementReferencePrior =
          replacementReferencePrior(scoped, forgedReference.reference(), authentic.referencePrior());
      ReopenedModulePublication canonicalReference = modules.reopen(forgedReference.reference());
      assertThat(canonicalReference.receipt().moduleVersion()).isEqualTo("v4");
      assertThat(canonicalReference.payloads()).hasSize(5);
      assertThat(forgedReference.sourceMapSha256())
          .isEqualTo(sha256(forgedReference.sourceMap()));

      ReopenedModulePublication originalBusiness = modules.reopen(authentic.businessCheckpoint());
      forgedBusiness =
          installSwappedAliasAndBusinessOwnerPublication(
              originalBusiness,
              modules,
              authentic.referenceCheckpoint(),
              target.referenceOutcome(),
              forgedReference,
              authentic.referencePrior(),
              replacementReferencePrior,
              authentic.businessPriors(),
              target);
      ReopenedModulePublication canonicalBusiness = modules.reopen(forgedBusiness.reference());
      assertThat(canonicalBusiness.receipt().moduleVersion()).isEqualTo("v4");
      assertThat(canonicalBusiness.payloads()).hasSize(5);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyCheckpointReader reader = new OntologyCheckpointReader(modules, steps);
      OntologyScopedCatalogCheckpoint originalReference =
          reader.reopenScopedCatalog(authentic.referenceCheckpoint(), scoped.step05().sourceBasis());
      OntologyScopedCatalogCheckpoint originalBusiness =
          reader.reopenScopedCatalog(authentic.businessCheckpoint(), scoped.step05().sourceBasis());
      assertThat(originalReference.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      assertThat(originalBusiness.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");

      // Each replacement is a canonical five-file Store publication before the joint Reader check.
      assertThat(modules.reopen(forgedReference.reference()).payloads()).hasSize(5);
      assertThat(modules.reopen(forgedBusiness.reference()).payloads()).hasSize(5);
      assertThat(reader.reopenScopedCatalog(forgedReference.reference(), scoped.step05().sourceBasis())
              .verifiedCheckpointReceipt()
              .moduleVersion())
          .isEqualTo("v4");
      assertThatThrownBy(
              () -> reader.reopenScopedCatalog(forgedBusiness.reference(), scoped.step05().sourceBasis()))
          .as("joint forged R+B publication must fail at the R alias/owner verification")
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ontology use checkpoint is invalid");
    }
  }

  @Test
  void freshStoreReaderRejectsReceiptValidCrossLocalAliasAndBusinessOwnerSwap()
      throws Exception {
    Path root = temporaryDirectory.resolve("source-selection-cross-local-alias-integrity");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);
    CanonicalArtifactPolicyRegistry policies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    OntologyScopedReferencePersistenceTest.ScopedCase scoped;
    AuthenticScopedPublication authentic;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyScopedRelationRequestTest.ReferenceCase crossLocal =
          OntologyScopedRelationRequestTest.sourceSelectionCase(false);
      scoped =
          OntologyScopedReferencePersistenceTest
              .prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
                  root, journal, modules, steps, controls, policies, crossLocal);
      authentic =
          publishAuthenticScoped(root, journal, modules, steps, controls, policies, scoped, true);
    }

    AliasSwapTarget target = findCrossLocalAliasSwapTarget(scoped, authentic);
    assertThat(target.sourceRef().taskRef())
        .as("cross-LOCAL SOURCE and CURRENT owners")
        .isNotEqualTo(target.currentRef().taskRef());

    AlteredPublication forgedReference;
    AlteredPublication forgedBusiness;
    OntologyRunInputs.PrerequisiteRun replacementReferencePrior;

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      ReopenedModulePublication originalReference = modules.reopen(authentic.referenceCheckpoint());
      forgedReference =
          installSwappedReferenceAliasPublication(
              originalReference, modules, target, true);
      replacementReferencePrior =
          replacementReferencePrior(scoped, forgedReference.reference(), authentic.referencePrior());
      ReopenedModulePublication canonicalReference = modules.reopen(forgedReference.reference());
      assertThat(canonicalReference.reference()).isEqualTo(forgedReference.reference());
      assertThat(canonicalReference.receipt().moduleVersion()).isEqualTo("v4");
      assertThat(canonicalReference.payloads()).hasSize(5);
      assertThat(forgedReference.sourceMapSha256())
          .isEqualTo(sha256(forgedReference.sourceMap()));
      assertThat(publishedResponse(canonicalReference, target.referenceTaskRef()))
          .as("forged R must retain the original model response body and relationship refs")
          .isEqualTo(target.referenceOutcome().response().orElseThrow().toJson());

      ReopenedModulePublication originalBusiness = modules.reopen(authentic.businessCheckpoint());
      forgedBusiness =
          installSwappedAliasAndBusinessOwnerPublication(
              originalBusiness,
              modules,
              authentic.referenceCheckpoint(),
              target.referenceOutcome(),
              forgedReference,
              authentic.referencePrior(),
              replacementReferencePrior,
              authentic.businessPriors(),
              target,
              true);
      ReopenedModulePublication canonicalBusiness = modules.reopen(forgedBusiness.reference());
      assertThat(canonicalBusiness.reference()).isEqualTo(forgedBusiness.reference());
      assertThat(canonicalBusiness.receipt().moduleVersion()).isEqualTo("v4");
      assertThat(canonicalBusiness.payloads()).hasSize(5);
      assertEveryBusinessOriginUsesReferenceSha(
          canonicalBusiness,
          target.referenceTaskRef(),
          forgedReference.sourceMapSha256());
      assertUntouchedSiblingBusinessOwners(
          originalBusiness, canonicalBusiness, target.businessTaskRef(), target.referenceTaskRef());
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyCheckpointReader reader = new OntologyCheckpointReader(modules, steps);
      OntologyScopedCatalogCheckpoint originalReference =
          reader.reopenScopedCatalog(authentic.referenceCheckpoint(), scoped.step05().sourceBasis());
      OntologyScopedCatalogCheckpoint originalBusiness =
          reader.reopenScopedCatalog(authentic.businessCheckpoint(), scoped.step05().sourceBasis());
      assertThat(originalReference.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      assertThat(originalBusiness.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      assertThat(reader.reopenScopedCatalog(forgedReference.reference(), scoped.step05().sourceBasis())
              .verifiedCheckpointReceipt().moduleVersion())
          .as("forged R must independently reopen before testing B alias ownership")
          .isEqualTo("v4");
      assertThatThrownBy(
              () -> reader.reopenScopedCatalog(forgedBusiness.reference(), scoped.step05().sourceBasis()))
          .as("cross-LOCAL forged B aliases must fail program-issued role verification")
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ontology use checkpoint is invalid");
    }
  }

  static AuthenticScopedPublication publishAuthenticScoped(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      OntologyScopedReferencePersistenceTest.ScopedCase scoped)
      throws Exception {
    return publishAuthenticScoped(root, journal, modules, steps, controls, policies, scoped, false);
  }

  private static AuthenticScopedPublication publishAuthenticScoped(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      boolean crossLocalReferenceFixture)
      throws Exception {
    OntologyP09StorageFixture.Step05 step05 = scoped.step05();
    OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
    OntologyRunInputs.PrerequisiteRun localPrior =
        prerequisiteRun(scoped, scoped.localCheckpoint(), scoped.localTaskRefs());
    String scopeHash = canonicalSha256(scoped.selection().receipt());
    String finalHash = canonicalSha256(stringArray(scoped.finalTaskRefs()));
    List<String> computationRefs =
        scoped.finalTaskRefs().stream()
            .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.COMPUTATION)
            .sorted()
            .toList();
    List<String> referenceRefs = scoped.referenceTaskRefs().stream().sorted().toList();
    List<String> businessRefs =
        scoped.finalTaskRefs().stream()
            .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.BUSINESS_BINDING)
            .sorted()
            .toList();
    assertThat(computationRefs).as("actual selected C tasks").isNotEmpty();
    assertThat(referenceRefs).as("actual selected R tasks").isNotEmpty();
    assertThat(businessRefs).as("actual selected B tasks").isNotEmpty();

    OntologyRequestFactory factory = new OntologyRequestFactory();
    Map<String, PreparedOntologyUseRequest> preparedComputations = new LinkedHashMap<>();
    for (String computationRef : computationRefs) {
      preparedComputations.put(
          computationRef,
          factory.prepareScopedComputationUse(
              scoped.manifest(),
              computationRef,
              scoped.scenario().fixture().corpus(),
              scoped.scenario().fixture().materials(),
              profile,
              OntologyUsePersistenceP09Test.actualIdentity(),
              scopeHash,
              finalHash,
              OntologyUseKind.COMPUTATION,
              "urn:sourceanalysis:ontology-computation-response-v1"));
    }
    OntologyUseRoundResultSet computationResults =
        new OntologyTaskExecutor(
                OntologyUsePersistenceP09Test.config(
                    Files.createDirectories(journal.resolve("computation-scoped")),
                    new ComputationProvider(preparedComputations),
                    run("computation-scoped"),
                    profile))
            .executeUses(new ArrayList<>(preparedComputations.values()), "ontologyEntryPair");
    assertThat(computationResults.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsExactlyElementsOf(computationRefs);
    assertThat(computationResults.outcomes())
        .allSatisfy(
            outcome ->
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    ModulePublicationReference computationCheckpoint =
        new OntologyCatalogPublisher(modules, steps, modules, controls)
            .publishScopedComputation(
                run("computation-scoped-catalog"),
                controls,
                step05.stepReference(),
                step05.sourceBasis(),
                scoped.manifest(),
                scoped.scenario().fixture().materials(),
                computationResults,
                scoped.selection(),
                List.of(),
                scoped.finalTaskRefs(),
                OntologyUseKind.COMPUTATION,
                profile,
                preparedComputations)
            .checkpoint();
    var reopenedComputation =
        new OntologyCheckpointReader(modules, steps)
            .reopenScopedComputation(computationCheckpoint, step05.sourceBasis());
    assertThat(reopenedComputation.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");

    Map<String, OntologyUsePrerequisites.Snapshot> publishedSnapshots =
        new LinkedHashMap<>(scoped.localSnapshots());
    reopenedComputation.publishedOutcomes().forEach(outcome -> publishedSnapshots.put(outcome.taskRef(), snapshot(outcome)));
    OntologyRunInputs.PrerequisiteRun computationPrior =
        prerequisiteRun(scoped, computationCheckpoint, computationRefs);

    Map<String, PreparedOntologyUseRequest> preparedReferences = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites> referencePrerequisites = new LinkedHashMap<>();
    for (String referenceRef : referenceRefs) {
      OntologyUsePrerequisites prerequisites = localPrerequisites(scoped, referenceRef);
      referencePrerequisites.put(referenceRef, prerequisites);
      preparedReferences.put(
          referenceRef,
          factory.prepareScopedRelationUse(
              scoped.manifest(),
              referenceRef,
              scoped.scenario().fixture().corpus(),
              scoped.scenario().fixture().materials(),
              prerequisites,
              profile,
              OntologyUsePersistenceP09Test.actualIdentity(),
              scopeHash,
              finalHash,
              OntologyUseKind.REFERENCE,
              REFERENCE_PROTOCOL,
              List.of(localPrior)));
    }
    StructuredModelProvider referenceProvider;
    if (crossLocalReferenceFixture) {
      referenceProvider =
          new OntologyScopedReferencePersistenceTest.ReferenceProvider(preparedReferences);
    } else {
      CrossSameLocalReferenceProvider sameLocalProvider =
          new CrossSameLocalReferenceProvider(preparedReferences);
      referenceProvider = sameLocalProvider;
    }
    OntologyUseRoundResultSet referenceResults =
        new OntologyTaskExecutor(
                OntologyUsePersistenceP09Test.config(
                    Files.createDirectories(journal.resolve("reference-scoped")),
                    referenceProvider,
                    run("reference-scoped"),
                    profile))
            .executeUses(new ArrayList<>(preparedReferences.values()), "ontologyEntryPair");
    if (!crossLocalReferenceFixture) {
      assertThat(referenceProvider).isInstanceOf(CrossSameLocalReferenceProvider.class);
      assertThat(((CrossSameLocalReferenceProvider) referenceProvider).crossedScenes())
          .as("scripted R must use two distinct definitions from one actual LOCAL")
          .isPositive();
    }
    assertThat(referenceResults.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsExactlyElementsOf(referenceRefs);
    assertThat(referenceResults.outcomes())
        .allSatisfy(
            outcome ->
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    ModulePublicationReference referenceCheckpoint =
        new OntologyCatalogPublisher(modules, steps, modules, controls)
            .publishScopedCatalog(
                run("reference-scoped-catalog"),
                controls,
                step05.stepReference(),
                step05.sourceBasis(),
                scoped.manifest(),
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                referenceResults,
                scoped.selection(),
                List.of(),
                scoped.finalTaskRefs(),
                OntologyUseKind.REFERENCE,
                profile,
                preparedReferences,
                referencePrerequisites,
                List.of(localPrior))
            .checkpoint();
    OntologyScopedCatalogCheckpoint reopenedReference =
        new OntologyCheckpointReader(modules, steps)
            .reopenScopedCatalog(referenceCheckpoint, step05.sourceBasis());
    assertThat(reopenedReference.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
    Map<String, OntologyUsePublishedOutcome> referenceByRef = new LinkedHashMap<>();
    reopenedReference.publishedOutcomes().forEach(
        outcome -> {
          referenceByRef.put(outcome.taskRef(), outcome);
          publishedSnapshots.put(outcome.taskRef(), snapshot(outcome));
        });
    OntologyRunInputs.PrerequisiteRun referencePrior =
        prerequisiteRun(
            scoped,
            referenceCheckpoint,
            reopenedReference.publishedOutcomes().stream()
                .map(OntologyUsePublishedOutcome::taskRef)
                .sorted()
                .toList());
    List<OntologyRunInputs.PrerequisiteRun> businessPriors =
        List.of(localPrior, referencePrior, computationPrior).stream()
            .sorted(Comparator.comparing(OntologyRunInputs.PrerequisiteRun::referenceKey))
            .toList();

    Map<String, PreparedOntologyUseRequest> preparedBusinesses = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites> businessPrerequisitesByTask = new LinkedHashMap<>();
    for (String businessRef : businessRefs) {
      UseTaskManifest.Task businessTask = scoped.manifest().task(businessRef);
      List<OntologyUsePrerequisites.Snapshot> businessSnapshots =
          businessTask.dependencyTaskRefs().stream().map(publishedSnapshots::get).toList();
      assertThat(businessSnapshots).doesNotContainNull();
      List<OntologyUsePublishedOutcome> publishedReferences =
          businessTask.dependencyTaskRefs().stream()
              .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.REFERENCE)
              .map(referenceByRef::get)
              .toList();
      assertThat(publishedReferences).doesNotContainNull();
      OntologyUsePrerequisites businessPrerequisites =
          OntologyUsePrerequisites.withPublishedReferenceEndpointProofs(
              businessSnapshots, publishedReferences);
      businessPrerequisitesByTask.put(businessRef, businessPrerequisites);
      preparedBusinesses.put(
          businessRef,
          factory.prepareScopedRelationUse(
              scoped.manifest(),
              businessRef,
              scoped.scenario().fixture().corpus(),
              scoped.scenario().fixture().materials(),
              businessPrerequisites,
              profile,
              OntologyUsePersistenceP09Test.actualIdentity(),
              scopeHash,
              finalHash,
              OntologyUseKind.BUSINESS_BINDING,
              BUSINESS_PROTOCOL,
              businessPriors));
    }
    OntologyUseRoundResultSet businessResults =
        new OntologyTaskExecutor(
                OntologyUsePersistenceP09Test.config(
                    Files.createDirectories(journal.resolve("business-scoped")),
                    new BusinessProvider(preparedBusinesses),
                    run("business-scoped"),
                    profile))
            .executeUses(new ArrayList<>(preparedBusinesses.values()), "ontologyEntryPair");
    assertThat(businessResults.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsExactlyElementsOf(businessRefs);
    assertThat(businessResults.outcomes())
        .allSatisfy(
            outcome ->
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    ModulePublicationReference businessCheckpoint =
        new OntologyCatalogPublisher(modules, steps, modules, controls)
            .publishScopedCatalog(
                run("business-scoped-catalog"),
                controls,
                step05.stepReference(),
                step05.sourceBasis(),
                scoped.manifest(),
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                businessResults,
                scoped.selection(),
                List.of(),
                scoped.finalTaskRefs(),
                OntologyUseKind.BUSINESS_BINDING,
                profile,
                preparedBusinesses,
                businessPrerequisitesByTask,
                businessPriors)
            .checkpoint();
    OntologyScopedCatalogCheckpoint reopenedBusiness =
        new OntologyCheckpointReader(modules, steps)
            .reopenScopedCatalog(businessCheckpoint, step05.sourceBasis());
    assertThat(reopenedBusiness.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
    assertThat(reopenedBusiness.verifiedPayloads()).hasSize(5);
    Map<String, OntologyUsePublishedOutcome> businessByRef = new LinkedHashMap<>();
    reopenedBusiness.publishedOutcomes().forEach(outcome -> businessByRef.put(outcome.taskRef(), outcome));
    return new AuthenticScopedPublication(
        scoped,
        referenceCheckpoint,
        businessCheckpoint,
        referenceByRef,
        businessByRef,
        referencePrior,
        businessPriors);
  }

  private static OntologyUsePrerequisites localPrerequisites(
      OntologyScopedReferencePersistenceTest.ScopedCase scoped, String referenceTaskRef) {
    UseTaskManifest.Task task = scoped.manifest().task(referenceTaskRef);
    assertThat(task.kind()).isEqualTo(OntologyUseKind.REFERENCE);
    return OntologyUsePrerequisites.of(
        task.dependencyTaskRefs().stream().map(scoped.localSnapshots()::get).toList());
  }

  private static Object publishScopedCatalogWithExpectedProtocol(
      OntologyCatalogPublisher publisher, Object... arguments) throws Exception {
    Method target = null;
    for (Method method : OntologyCatalogPublisher.class.getMethods()) {
      Class<?>[] parameterTypes = method.getParameterTypes();
      if ("publishScopedCatalog".equals(method.getName())
          && parameterTypes.length == 19
          && parameterTypes[17].getName().equals(
              "org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet")
          && parameterTypes[18] == String.class) {
        target = method;
        break;
      }
    }
    assertThat(target)
        .as("Publisher exposes the frozen expected-reference-protocol overload")
        .isNotNull();
    if (target == null) {
      throw new AssertionError("missing expected-protocol publishScopedCatalog overload");
    }
    try {
      return target.invoke(publisher, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("protocol-bound catalog publish failed", cause);
    }
  }

  private static AliasSwapTarget findSameLocalAliasSwapTarget(
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      AuthenticScopedPublication authentic) {
    Map<OntologyRecordRef, JsonNode> concreteLocalDirectory = concreteLocalDirectory(scoped);
    assertThat(concreteLocalDirectory)
        .as("the published LOCAL directory must contain concrete definitions")
        .isNotEmpty();
    for (OntologyUsePublishedOutcome referenceOutcome : authentic.referenceOutcomes().values()) {
      ObjectNode sourceMap = referenceOutcome.sourceMap();
      ObjectNode entityCatalog = requiredObject(sourceMap, "useFirstEntityCatalog");
      ObjectNode endpointCatalog = requiredObject(sourceMap, "useFirstEndpointCatalog");
      JsonNode response = referenceOutcome.response().orElseThrow().toJson();
      JsonNode comparisons = response.path("comparisons");
      var comparisonEntries = comparisons.fields();
      while (comparisonEntries.hasNext()) {
        Map.Entry<String, JsonNode> comparisonEntry = comparisonEntries.next();
        String sceneKey = comparisonEntry.getKey();
        JsonNode responseScene = comparisonEntry.getValue();
        JsonNode endpointScene = endpointCatalog.path(sceneKey);
        if (!responseScene.isObject() || !endpointScene.isObject()) continue;
        for (JsonNode binding : responseScene.path("bindings")) {
          String sourceAlias = binding.path("sourceEntityKey").asText();
          String currentAlias = binding.path("currentEntityKey").asText();
          if (sourceAlias.isBlank()
              || currentAlias.isBlank()
              || !sourceAlias.startsWith("entity-")
              || !currentAlias.startsWith("entity-")
              || sourceAlias.equals(currentAlias)) {
            continue;
          }
          OntologyRecordRef sourceRef = recordRef(entityCatalog.path(sourceAlias));
          OntologyRecordRef currentRef = recordRef(entityCatalog.path(currentAlias));
          if (sourceRef == null
              || currentRef == null
              || sourceRef.equals(currentRef)
              || !sourceRef.taskRef().equals(currentRef.taskRef())
              || !concreteLocalDirectory.containsKey(sourceRef)
              || !concreteLocalDirectory.containsKey(currentRef)) {
            continue;
          }
          ObjectNode candidateDefinitions =
              requiredObject(endpointScene, "candidateDefinitions");
          ObjectNode currentDefinitions = requiredObject(endpointScene, "currentDefinitions");
          assertThat(candidateDefinitions.path(sourceAlias)).isEqualTo(sourceRef.toJson());
          assertThat(currentDefinitions.path(currentAlias)).isEqualTo(currentRef.toJson());
          JsonNode relation = binding.path("relation");
          Set<OntologyRecordRef> endpoints =
              new LinkedHashSet<>(
                  List.of(recordRef(relation.path("fromEntityRef")), recordRef(relation.path("toEntityRef"))));
          if (!endpoints.equals(new LinkedHashSet<>(List.of(sourceRef, currentRef)))) continue;
          OntologyRecordRef relationRef =
              validReferences(referenceOutcome.validation()).stream()
                  .filter(value -> "relations".equals(value.category()))
                  .filter(value -> response.at(value.path()).equals(relation))
                  .findFirst()
                  .orElse(null);
          if (relationRef == null) continue;
          assertThat(relationRef.path())
              .as("the selected relation must be present in the genuine R valid-reference catalog")
              .startsWith("/comparisons/" + pointerToken(sceneKey) + "/bindings/");
          for (Map.Entry<String, OntologyUsePublishedOutcome> businessEntry :
              authentic.businessOutcomes().entrySet()) {
            OntologyUsePublishedOutcome businessOutcome = businessEntry.getValue();
            ObjectNode businessMap = businessOutcome.sourceMap();
            if (!businessMap.path("useFirstReferenceOrigins").has(referenceOutcome.taskRef())) {
              continue;
            }
            var bindings = businessMap.path("availableBindings").fields();
            while (bindings.hasNext()) {
              Map.Entry<String, JsonNode> bindingEntry = bindings.next();
              JsonNode available = bindingEntry.getValue();
              if (!relationRef.toJson().equals(available.path("relationRef"))) continue;
              JsonNode owners = available.path("owners");
              assertThat(owners.path("SOURCE")).isEqualTo(sourceRef.toJson());
              assertThat(owners.path("CURRENT")).isEqualTo(currentRef.toJson());
              return new AliasSwapTarget(
                  referenceOutcome.taskRef(),
                  businessEntry.getKey(),
                  bindingEntry.getKey(),
                  sceneKey,
                  sourceAlias,
                  currentAlias,
                  sourceRef,
                  currentRef,
                  relationRef,
                  referenceOutcome,
                  businessOutcome);
            }
          }
        }
      }
    }
    throw new AssertionError(
        "actual published R/B fixture lacks a same-LOCAL concrete A/B relation with SOURCE/CURRENT owners");
  }

  private static Map<OntologyRecordRef, JsonNode> concreteLocalDirectory(
      OntologyScopedReferencePersistenceTest.ScopedCase scoped) {
    Map<OntologyRecordRef, JsonNode> result = new LinkedHashMap<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : scoped.localSnapshots().values()) {
      JsonNode response = snapshot.response().toJson();
      for (OntologyRecordRef reference : snapshot.validReferences()) {
        if (!"entities".equals(reference.category())) continue;
        JsonNode value = response.at(reference.path());
        String modelingKind = value.path("modelingKind").asText();
        if (value.isObject()
            && ("BUSINESS_ENTITY".equals(modelingKind) || "SUBTYPE".equals(modelingKind))) {
          result.put(reference, value);
        }
      }
    }
    return result;
  }

  private static AliasSwapTarget findCrossLocalAliasSwapTarget(
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      AuthenticScopedPublication authentic) {
    Map<OntologyRecordRef, JsonNode> concreteLocalDirectory = concreteLocalDirectory(scoped);
    Map<String, List<OntologyRecordRef>> concreteByTask = new LinkedHashMap<>();
    concreteLocalDirectory.keySet()
        .forEach(
            reference ->
                concreteByTask
                    .computeIfAbsent(reference.taskRef(), ignored -> new ArrayList<>())
                    .add(reference));

    for (OntologyUsePublishedOutcome referenceOutcome : authentic.referenceOutcomes().values()) {
      if (!"SOURCE_SELECTION"
          .equals(
              scoped
                  .manifest()
                  .task(referenceOutcome.taskRef())
                  .recipe()
                  .path("kindVariant")
                  .asText())) {
        continue;
      }
      ObjectNode sourceMap = referenceOutcome.sourceMap();
      ObjectNode entityCatalog = requiredObject(sourceMap, "useFirstEntityCatalog");
      ObjectNode endpointCatalog = requiredObject(sourceMap, "useFirstEndpointCatalog");
      JsonNode response = referenceOutcome.response().orElseThrow().toJson();
      var comparisonEntries = response.path("comparisons").fields();
      while (comparisonEntries.hasNext()) {
        Map.Entry<String, JsonNode> comparisonEntry = comparisonEntries.next();
        String sceneKey = comparisonEntry.getKey();
        JsonNode responseScene = comparisonEntry.getValue();
        JsonNode endpointScene = endpointCatalog.path(sceneKey);
        if (!responseScene.isObject() || !endpointScene.isObject()) continue;
        JsonNode candidateDefinitions = endpointScene.path("candidateDefinitions");
        JsonNode currentDefinitions = endpointScene.path("currentDefinitions");
        if (!candidateDefinitions.isObject() || !currentDefinitions.isObject()) continue;

        for (JsonNode binding : responseScene.path("bindings")) {
          String sourceAlias = binding.path("sourceEntityKey").asText();
          String currentAlias = binding.path("currentEntityKey").asText();
          if (sourceAlias.isBlank() || currentAlias.isBlank() || sourceAlias.equals(currentAlias)) {
            continue;
          }
          OntologyRecordRef sourceRef = recordRef(entityCatalog.path(sourceAlias));
          OntologyRecordRef currentRef = recordRef(entityCatalog.path(currentAlias));
          if (sourceRef == null
              || currentRef == null
              || sourceRef.taskRef().equals(currentRef.taskRef())) {
            continue;
          }
          List<OntologyRecordRef> sourceDefinitions =
              concreteByTask.getOrDefault(sourceRef.taskRef(), List.of());
          List<OntologyRecordRef> currentDefinitionsForTask =
              concreteByTask.getOrDefault(currentRef.taskRef(), List.of());
          if (sourceDefinitions.size() != 1
              || currentDefinitionsForTask.size() != 1
              || !sourceDefinitions.contains(sourceRef)
              || !currentDefinitionsForTask.contains(currentRef)) {
            continue;
          }
          assertThat(scoped.manifest().task(sourceRef.taskRef()).kind())
              .as("published SOURCE owner must be a LOCAL task")
              .isEqualTo(OntologyUseKind.LOCAL);
          assertThat(scoped.manifest().task(currentRef.taskRef()).kind())
              .as("published CURRENT owner must be a LOCAL task")
              .isEqualTo(OntologyUseKind.LOCAL);
          assertThat(sourceDefinitions)
              .as("published SOURCE LOCAL must have one concrete definition")
              .hasSize(1);
          assertThat(currentDefinitionsForTask)
              .as("published CURRENT LOCAL must have one concrete definition")
              .hasSize(1);
          assertThat(entityCatalog.path(sourceAlias)).isEqualTo(sourceRef.toJson());
          assertThat(entityCatalog.path(currentAlias)).isEqualTo(currentRef.toJson());
          assertThat(candidateDefinitions.path(sourceAlias)).isEqualTo(sourceRef.toJson());
          assertThat(currentDefinitions.path(currentAlias)).isEqualTo(currentRef.toJson());

          JsonNode relation = binding.path("relation");
          if (!relation.isObject()) continue;
          List<OntologyRecordRef> validReferenceCatalog =
              validReferences(referenceOutcome.validation());
          OntologyRecordRef relationRef =
              validReferenceCatalog.stream()
                  .filter(value -> "relations".equals(value.category()))
                  .filter(value -> response.at(value.path()).equals(relation))
                  .findFirst()
                  .orElse(null);
          if (relationRef == null) continue;
          assertThat(validReferenceCatalog).contains(relationRef);

          for (Map.Entry<String, OntologyUsePublishedOutcome> businessEntry :
              authentic.businessOutcomes().entrySet()) {
            OntologyUsePublishedOutcome businessOutcome = businessEntry.getValue();
            ObjectNode businessMap = businessOutcome.sourceMap();
            if (!businessMap.path("useFirstReferenceOrigins").has(referenceOutcome.taskRef())) {
              continue;
            }
            var availableBindings = businessMap.path("availableBindings").fields();
            while (availableBindings.hasNext()) {
              Map.Entry<String, JsonNode> availableEntry = availableBindings.next();
              JsonNode available = availableEntry.getValue();
              if (!relationRef.toJson().equals(available.path("relationRef"))) continue;
              JsonNode owners = available.path("owners");
              if (!owners.path("SOURCE").isObject()
                  || !owners.path("CURRENT").isObject()
                  || !owners.path("SOURCE").equals(sourceRef.toJson())
                  || !owners.path("CURRENT").equals(currentRef.toJson())) {
                continue;
              }
              assertThat(owners.path("SOURCE")).isEqualTo(sourceRef.toJson());
              assertThat(owners.path("CURRENT")).isEqualTo(currentRef.toJson());
              return new AliasSwapTarget(
                  referenceOutcome.taskRef(),
                  businessEntry.getKey(),
                  availableEntry.getKey(),
                  sceneKey,
                  sourceAlias,
                  currentAlias,
                  sourceRef,
                  currentRef,
                  relationRef,
                  referenceOutcome,
                  businessOutcome);
            }
          }
        }
      }
    }
    throw new AssertionError(
        "actual published R/B fixture lacks a cross-LOCAL concrete A/B relation with exactly one definition per owner");
  }

  private static List<OntologyRecordRef> validReferences(JsonNode validation) {
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : validation.path("validReferenceCatalog")) {
      result.add(recordRef(value));
    }
    return result;
  }

  private static OntologyRecordRef recordRef(JsonNode value) {
    if (!value.isObject()
        || value.path("taskRef").asText().isBlank()
        || value.path("category").asText().isBlank()
        || value.path("path").asText().isBlank()) {
      return null;
    }
    return new OntologyRecordRef(
        value.path("taskRef").asText(),
        value.path("category").asText(),
        value.path("path").asText());
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static AlteredPublication installSwappedReferenceAliasPublication(
      ReopenedModulePublication original,
      CanonicalModuleArtifactStore modules,
      AliasSwapTarget target) {
    return installSwappedReferenceAliasPublication(original, modules, target, false);
  }

  private static AlteredPublication installSwappedReferenceAliasPublication(
      ReopenedModulePublication original,
      CanonicalModuleArtifactStore modules,
      AliasSwapTarget target,
      boolean crossLocalAliasKeyRenaming) {
    Map<String, List<ObjectNode>> jsonl = new HashMap<>();
    Map<String, ObjectNode> documents = new HashMap<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      if (payload.descriptor().fileName().endsWith(".jsonl")) {
        jsonl.put(
            payload.descriptor().fileName(),
            OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8()));
      } else {
        ObjectNode document = (ObjectNode) CODEC.parseCanonical(payload.canonicalUtf8());
        document.remove("artifactId");
        document.remove("artifactType");
        documents.put(payload.descriptor().fileName(), document);
      }
    }

    String sourceMapSha256 = null;
    ObjectNode alteredSourceMap = null;
    for (ObjectNode row : jsonl.get("ontology-source-map.jsonl")) {
      if (!"SOURCE_MAP".equals(row.path("recordKind").asText())
          || !target.referenceTaskRef().equals(row.path("taskRef").asText())) {
        continue;
      }
      alteredSourceMap = ((ObjectNode) row.path("sourceMap")).deepCopy();
      ObjectNode entityCatalog = requiredObject(alteredSourceMap, "useFirstEntityCatalog");
      assertThat(entityCatalog.path(target.sourceAlias())).isEqualTo(target.sourceRef().toJson());
      assertThat(entityCatalog.path(target.currentAlias())).isEqualTo(target.currentRef().toJson());
      if (crossLocalAliasKeyRenaming) {
        swapAliasKeys(entityCatalog, target.sourceAlias(), target.currentAlias());
      } else {
        entityCatalog.set(target.sourceAlias(), target.currentRef().toJson());
        entityCatalog.set(target.currentAlias(), target.sourceRef().toJson());
      }

      ObjectNode endpointCatalog = requiredObject(alteredSourceMap, "useFirstEndpointCatalog");
      endpointCatalog.fields().forEachRemaining(scene -> {
        ObjectNode endpointScene = (ObjectNode) scene.getValue();
        for (String field : List.of("candidateDefinitions", "currentDefinitions")) {
          ObjectNode members = requiredObject(endpointScene, field);
          if (crossLocalAliasKeyRenaming) {
            if (members.has(target.sourceAlias())) {
              assertThat(members.path(target.sourceAlias())).isEqualTo(target.sourceRef().toJson());
            }
            if (members.has(target.currentAlias())) {
              assertThat(members.path(target.currentAlias())).isEqualTo(target.currentRef().toJson());
            }
            swapAliasKeys(members, target.sourceAlias(), target.currentAlias());
          } else {
            if (members.has(target.sourceAlias())) {
              assertThat(members.path(target.sourceAlias())).isEqualTo(target.sourceRef().toJson());
              members.set(target.sourceAlias(), target.currentRef().toJson());
            }
            if (members.has(target.currentAlias())) {
              assertThat(members.path(target.currentAlias())).isEqualTo(target.currentRef().toJson());
              members.set(target.currentAlias(), target.sourceRef().toJson());
            }
          }
        }
      });
      sourceMapSha256 = sha256(alteredSourceMap);
      row.set("sourceMap", alteredSourceMap);
      row.put("sourceMapSha256", sourceMapSha256);
      break;
    }
    assertThat(alteredSourceMap).as("R source-map row").isNotNull();
    assertThat(sourceMapSha256).as("forged R source-map SHA").isNotBlank();

    int resultUpdates = 0;
    for (ObjectNode row : jsonl.get("ontology-pair-results.jsonl")) {
      if (target.referenceTaskRef().equals(row.path("outcome").path("taskRef").asText())) {
        row.put("sourceMapSha256", sourceMapSha256);
        resultUpdates++;
      }
    }
    assertThat(resultUpdates).isEqualTo(1);
    ObjectNode catalog = documents.get("ontology-catalog.json");
    int candidateUpdates = 0;
    for (JsonNode candidate : catalog.path("candidateRecords")) {
      if (target.referenceTaskRef().equals(candidate.path("ref").path("taskRef").asText())) {
        ((ObjectNode) candidate).put("sourceMapSha256", sourceMapSha256);
        candidateUpdates++;
      }
    }
    assertThat(candidateUpdates).isGreaterThan(0);
    refreshAdmission(documents, catalog);

    List<CanonicalModulePayload> payloads =
        canonicalPayloads(original, modules, jsonl, documents);
    InstalledModulePublication installed =
        modules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run("swapped-reference-alias"),
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                original.receipt().moduleVersion(),
                original.receipt().upstreamArtifacts(),
                original.receipt().controls(),
                original.receipt().status(),
                original.receipt().gapRefs(),
                payloads));
    return new AlteredPublication(
        installed.reference(),
        target.businessTaskRef(),
        target.referenceTaskRef(),
        sourceMapSha256,
        alteredSourceMap,
        target.referenceOutcome().sourceMap().path("useFirstReferenceOrigins"));
  }

  private static void swapAliasKeys(
      ObjectNode members, String sourceAlias, String currentAlias) {
    JsonNode sourceValue = members.get(sourceAlias);
    JsonNode currentValue = members.get(currentAlias);
    if (sourceValue != null) sourceValue = sourceValue.deepCopy();
    if (currentValue != null) currentValue = currentValue.deepCopy();
    members.remove(sourceAlias);
    members.remove(currentAlias);
    if (sourceValue != null) members.set(currentAlias, sourceValue);
    if (currentValue != null) members.set(sourceAlias, currentValue);
  }

  private static AlteredPublication installSwappedAliasAndBusinessOwnerPublication(
      ReopenedModulePublication original,
      CanonicalModuleArtifactStore modules,
      ModulePublicationReference originalReference,
      OntologyUsePublishedOutcome referenceOutcome,
      AlteredPublication forgedReference,
      OntologyRunInputs.PrerequisiteRun originalReferencePrior,
      OntologyRunInputs.PrerequisiteRun replacementReferencePrior,
      List<OntologyRunInputs.PrerequisiteRun> originalBusinessPriors,
      AliasSwapTarget target) {
    return installSwappedAliasAndBusinessOwnerPublication(
        original,
        modules,
        originalReference,
        referenceOutcome,
        forgedReference,
        originalReferencePrior,
        replacementReferencePrior,
        originalBusinessPriors,
        target,
        false);
  }

  private static AlteredPublication installSwappedAliasAndBusinessOwnerPublication(
      ReopenedModulePublication original,
      CanonicalModuleArtifactStore modules,
      ModulePublicationReference originalReference,
      OntologyUsePublishedOutcome referenceOutcome,
      AlteredPublication forgedReference,
      OntologyRunInputs.PrerequisiteRun originalReferencePrior,
      OntologyRunInputs.PrerequisiteRun replacementReferencePrior,
      List<OntologyRunInputs.PrerequisiteRun> originalBusinessPriors,
      AliasSwapTarget target,
      boolean refreshEveryBusinessReferenceOrigin) {
    assertThat(originalReferencePrior.checkpoint()).isEqualTo(originalReference);
    Map<String, List<ObjectNode>> jsonl = new HashMap<>();
    Map<String, ObjectNode> documents = new HashMap<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      if (payload.descriptor().fileName().endsWith(".jsonl")) {
        jsonl.put(
            payload.descriptor().fileName(),
            OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8()));
      } else {
        ObjectNode document = (ObjectNode) CODEC.parseCanonical(payload.canonicalUtf8());
        document.remove("artifactId");
        document.remove("artifactType");
        documents.put(payload.descriptor().fileName(), document);
      }
    }

    String businessTaskRef = null;
    String referenceTaskRef = null;
    String sourceMapSha256 = null;
    ObjectNode alteredSourceMap = null;
    Map<String, String> sourceMapShaByBusinessTask = new LinkedHashMap<>();
    for (ObjectNode row : jsonl.get("ontology-source-map.jsonl")) {
      JsonNode sourceMapNode = row.path("sourceMap");
      if (!(sourceMapNode instanceof ObjectNode sourceMap)
          || !"SOURCE_MAP".equals(row.path("recordKind").asText())
          || (!refreshEveryBusinessReferenceOrigin
              && !target.businessTaskRef().equals(row.path("taskRef").asText()))) {
        continue;
      }
      JsonNode origins = sourceMap.path("useFirstReferenceOrigins");
      if (!origins.isObject() || !origins.has(target.referenceTaskRef())) continue;
      ObjectNode replacementOrigin =
          requiredObject(
              requiredObject(sourceMap, "useFirstReferenceOrigins"),
              target.referenceTaskRef());
      assertThat(replacementOrigin.path("sourceKey").asText())
          .isEqualTo(referenceOutcome.sourceMap().path("sourceKey").asText());
      assertThat(replacementOrigin.path("inputFingerprint").asText())
          .isEqualTo(referenceOutcome.inputFingerprint());
      assertThat(replacementOrigin.path("responseFingerprint").asText())
          .isEqualTo(referenceOutcome.responseFingerprint());
      replacementOrigin.put("sourceMapSha256", forgedReference.sourceMapSha256());

      String rowBusinessTaskRef = row.path("taskRef").asText();
      if (target.businessTaskRef().equals(rowBusinessTaskRef)) {
        ObjectNode available = requiredObject(sourceMap, "availableBindings");
        ObjectNode selectedBinding = requiredObject(available, target.bindingKey());
        assertThat(selectedBinding.path("relationRef")).isEqualTo(target.relationRef().toJson());
        ObjectNode owners = requiredObject(selectedBinding, "owners");
        assertThat(owners.path("SOURCE")).isEqualTo(target.sourceRef().toJson());
        assertThat(owners.path("CURRENT")).isEqualTo(target.currentRef().toJson());
        owners.set("SOURCE", target.currentRef().toJson());
        owners.set("CURRENT", target.sourceRef().toJson());
        businessTaskRef = rowBusinessTaskRef;
        referenceTaskRef = target.referenceTaskRef();
      }

      ObjectNode changedSourceMap = sourceMap.deepCopy();
      String alteredSourceMapSha256 = sha256(changedSourceMap);
      row.set("sourceMap", changedSourceMap);
      row.put("sourceMapSha256", alteredSourceMapSha256);
      sourceMapShaByBusinessTask.put(rowBusinessTaskRef, alteredSourceMapSha256);
      if (target.businessTaskRef().equals(rowBusinessTaskRef)) {
        sourceMapSha256 = alteredSourceMapSha256;
        alteredSourceMap = changedSourceMap.deepCopy();
      }
      if (!refreshEveryBusinessReferenceOrigin) break;
    }
    assertThat(businessTaskRef).isEqualTo(target.businessTaskRef());
    assertThat(referenceTaskRef).isEqualTo(target.referenceTaskRef());
    assertThat(alteredSourceMap).isNotNull();

    int resultUpdates = 0;
    Set<String> resultTaskRefs = new LinkedHashSet<>();
    for (ObjectNode row : jsonl.get("ontology-pair-results.jsonl")) {
      String resultTaskRef = row.path("outcome").path("taskRef").asText();
      String updatedSourceMapSha256 = sourceMapShaByBusinessTask.get(resultTaskRef);
      if (updatedSourceMapSha256 != null) {
        row.put("sourceMapSha256", updatedSourceMapSha256);
        resultTaskRefs.add(resultTaskRef);
        resultUpdates++;
      }
    }
    assertThat(resultUpdates).isEqualTo(sourceMapShaByBusinessTask.size());
    assertThat(resultTaskRefs)
        .containsExactlyInAnyOrderElementsOf(sourceMapShaByBusinessTask.keySet());
    ObjectNode catalog = documents.get("ontology-catalog.json");
    int candidateUpdates = 0;
    Set<String> candidateTaskRefs = new LinkedHashSet<>();
    for (JsonNode candidate : catalog.path("candidateRecords")) {
      String candidateTaskRef = candidate.path("ref").path("taskRef").asText();
      String updatedSourceMapSha256 = sourceMapShaByBusinessTask.get(candidateTaskRef);
      if (updatedSourceMapSha256 != null) {
        ((ObjectNode) candidate).put("sourceMapSha256", updatedSourceMapSha256);
        candidateTaskRefs.add(candidateTaskRef);
        candidateUpdates++;
      }
    }
    assertThat(candidateUpdates).isPositive();
    assertThat(candidateTaskRefs)
        .containsExactlyInAnyOrderElementsOf(sourceMapShaByBusinessTask.keySet());

    List<OntologyRunInputs.PrerequisiteRun> replacementPriors =
        new ArrayList<>();
    for (OntologyRunInputs.PrerequisiteRun prior : originalBusinessPriors) {
      replacementPriors.add(
          prior.checkpoint().equals(originalReference)
              ? replacementReferencePrior
              : prior);
    }
    replacementPriors.sort(Comparator.comparing(OntologyRunInputs.PrerequisiteRun::referenceKey));
    ArrayNode replacementWire = OntologyRuntimeCodec.prerequisiteRunsToJson(replacementPriors);
    replacePrerequisiteRuns(documents, replacementWire);
    jsonl.values().forEach(rows -> rows.forEach(row -> replacePrerequisiteRuns(row, replacementWire)));
    refreshAdmission(documents, catalog);

    List<ArtifactReference> upstream = new ArrayList<>();
    Set<String> originalReferencePayloadIds =
        new LinkedHashSet<>(
            modules.reopen(originalReference).receipt().payloadArtifacts().stream()
                .map(value -> value.artifactId().value())
                .toList());
    for (ArtifactReference reference : original.receipt().upstreamArtifacts()) {
      if (!originalReferencePayloadIds.contains(reference.artifactId().value())) {
        upstream.add(reference);
      }
    }
    modules
        .reopen(forgedReference.reference())
        .receipt()
        .payloadArtifacts()
        .forEach(value -> upstream.add(new ArtifactReference(value.artifactId(), value.sha256())));
    upstream.sort(
        Comparator.comparing((ArtifactReference value) -> value.artifactId().value())
            .thenComparing(value -> value.sha256().value()));

    InstalledModulePublication installed =
        modules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run("swapped-reference-alias-business-owner"),
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                original.receipt().moduleVersion(),
                upstream,
                original.receipt().controls(),
                original.receipt().status(),
                original.receipt().gapRefs(),
                canonicalPayloads(original, modules, jsonl, documents)));
    return new AlteredPublication(
        installed.reference(),
        businessTaskRef,
        referenceTaskRef,
        sourceMapSha256,
        alteredSourceMap,
        referenceOutcome.sourceMap().path("useFirstReferenceOrigins").path(referenceTaskRef));
  }

  private static List<CanonicalModulePayload> canonicalPayloads(
      ReopenedModulePublication original,
      CanonicalModuleArtifactStore modules,
      Map<String, List<ObjectNode>> jsonl,
      Map<String, ObjectNode> documents) {
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      String fileName = payload.descriptor().fileName();
      if (fileName.endsWith(".jsonl")) {
        payloads.add(
            OntologyPublicationSupport.jsonlPayload(
                modules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                jsonl.get(fileName)));
      } else {
        payloads.add(
            OntologyPublicationSupport.standalonePayload(
                modules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                documents.get(fileName)));
      }
    }
    payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    return payloads;
  }

  private static void refreshAdmission(
      Map<String, ObjectNode> documents, ObjectNode catalog) {
    ObjectNode coverage = documents.get("ontology-coverage.json");
    ObjectNode selectedScope = (ObjectNode) coverage.path("selectedScope");
    ObjectNode scopeBinding = JSON.createObjectNode();
    scopeBinding.put("manifestSha256", catalog.path("manifestSha256").asText());
    scopeBinding.put("scopeReceiptSha256", selectedScope.path("scopeReceiptSha256").asText());
    scopeBinding.put("finalTaskRefsSha256", selectedScope.path("finalTaskRefsSha256").asText());
    scopeBinding.put("stageTaskRefsSha256", selectedScope.path("stageTaskRefsSha256").asText());
    scopeBinding.put("operation", catalog.path("operation").asText());
    scopeBinding.set("readingKind", catalog.path("readingKind").deepCopy());
    scopeBinding.put("stageKind", catalog.path("readingKind").asText());
    scopeBinding.set("prerequisiteRuns", catalog.path("prerequisiteRuns").deepCopy());
    ObjectNode admission = documents.get("ontology-admission.json");
    admission.put("catalogSha256", canonicalSha256(catalog));
    admission.put("scopeSha256", canonicalSha256(scopeBinding));
  }

  private static void replacePrerequisiteRuns(
      Map<String, ObjectNode> documents, ArrayNode replacement) {
    documents.values().forEach(document -> replacePrerequisiteRuns((JsonNode) document, replacement));
  }

  private static void replacePrerequisiteRuns(JsonNode node, ArrayNode replacement) {
    if (node instanceof ObjectNode object) {
      if (object.has("prerequisiteRuns")) {
        object.set("prerequisiteRuns", replacement.deepCopy());
      }
      object.fields().forEachRemaining(entry -> replacePrerequisiteRuns(entry.getValue(), replacement));
    } else if (node instanceof ArrayNode array) {
      array.forEach(value -> replacePrerequisiteRuns(value, replacement));
    }
  }

  private static ObjectNode requiredObject(JsonNode parent, String field) {
    JsonNode value = parent.path(field);
    if (!(value instanceof ObjectNode object)) {
      throw new AssertionError("expected object field: " + field);
    }
    return object;
  }

  private static JsonNode publishedResponse(
      ReopenedModulePublication publication, String taskRef) {
    for (VerifiedCanonicalPayload payload : publication.payloads()) {
      if (!"ontology-pair-results.jsonl".equals(payload.descriptor().fileName())) continue;
      for (ObjectNode row : OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8())) {
        if (!"OUTCOME".equals(row.path("recordKind").asText())
            || !taskRef.equals(row.path("outcome").path("taskRef").asText())) {
          continue;
        }
        JsonNode response = row.path("outcome").path("response");
        if (response.isObject()) return response;
        throw new AssertionError("published outcome has no response: " + taskRef);
      }
    }
    throw new AssertionError("published outcome is absent: " + taskRef);
  }

  private static OntologyRunInputs.PrerequisiteRun replacementReferencePrior(
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      ModulePublicationReference replacementReference,
      OntologyRunInputs.PrerequisiteRun originalReferencePrior) {
    AnalysisStepModuleAddress address =
        (AnalysisStepModuleAddress) replacementReference.address();
    return new OntologyRunInputs.PrerequisiteRun(
        address.runId(),
        replacementReference,
        scoped.manifest().sourceKey(),
        scoped.manifest().canonicalSha256(),
        originalReferencePrior.outcomeTaskRefsSha256());
  }

  private static OntologyRunInputs.PrerequisiteRun prerequisiteRun(
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      ModulePublicationReference checkpoint,
      List<String> outcomeTaskRefs) {
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) checkpoint.address();
    return new OntologyRunInputs.PrerequisiteRun(
        address.runId(),
        checkpoint,
        scoped.manifest().sourceKey(),
        scoped.manifest().canonicalSha256(),
        canonicalSha256(stringArray(outcomeTaskRefs)));
  }

  private static OntologyUsePrerequisites.Snapshot snapshot(OntologyUsePublishedOutcome outcome) {
    OntologyUseResponse response = outcome.response().orElseThrow();
    ObjectNode validation = outcome.validation();
    List<OntologyRecordRef> validReferences = new ArrayList<>();
    for (JsonNode value : validation.path("validReferenceCatalog")) {
      validReferences.add(
          new OntologyRecordRef(
              value.path("taskRef").asText(),
              value.path("category").asText(),
              value.path("path").asText()));
    }
    validation.remove(
        List.of("structureValid", "contractComplete", "semanticReviewState", "validReferenceCatalog", "admission"));
    return new OntologyUsePrerequisites.Snapshot(
        outcome.taskRef(), outcome.kind(), response, validation, validReferences);
  }

  private static void assertActualReferenceOrigin(
      OntologyUsePublishedOutcome business,
      OntologyUsePublishedOutcome reference,
      String referenceTaskRef) {
    JsonNode origin = business.sourceMap().path("useFirstReferenceOrigins").path(referenceTaskRef);
    assertThat(origin.isObject()).isTrue();
    assertThat(origin.path("sourceKey")).isEqualTo(reference.sourceMap().path("sourceKey"));
    assertThat(origin.path("inputFingerprint").asText()).isEqualTo(reference.inputFingerprint());
    assertThat(origin.path("responseFingerprint").asText()).isEqualTo(reference.responseFingerprint());
    assertThat(origin.path("sourceMapSha256").asText()).isEqualTo(sha256(reference.sourceMap()));
  }

  private static void assertEveryBusinessOriginUsesReferenceSha(
      ReopenedModulePublication publication, String referenceTaskRef, String expectedSourceMapSha256) {
    int originCount = 0;
    for (ObjectNode row : sourceMapRows(publication)) {
      JsonNode origin = row.path("sourceMap").path("useFirstReferenceOrigins").path(referenceTaskRef);
      if (!origin.isObject()) continue;
      assertThat(origin.path("sourceMapSha256").asText()).isEqualTo(expectedSourceMapSha256);
      originCount++;
    }
    assertThat(originCount)
        .as("every B source-map row citing the forged R must carry the forged R SHA")
        .isPositive();
  }

  private static void assertUntouchedSiblingBusinessOwners(
      ReopenedModulePublication original,
      ReopenedModulePublication altered,
      String targetBusinessTaskRef,
      String referenceTaskRef) {
    Map<String, ObjectNode> originalMaps = sourceMapsByTask(original);
    Map<String, ObjectNode> alteredMaps = sourceMapsByTask(altered);
    int siblingCount = 0;
    for (Map.Entry<String, ObjectNode> entry : originalMaps.entrySet()) {
      String taskRef = entry.getKey();
      JsonNode originalOrigin =
          entry.getValue().path("useFirstReferenceOrigins").path(referenceTaskRef);
      if (!originalOrigin.isObject() || taskRef.equals(targetBusinessTaskRef)) continue;
      ObjectNode alteredMap = alteredMaps.get(taskRef);
      assertThat(alteredMap).isNotNull();
      assertThat(alteredMap.path("availableBindings"))
          .as("non-target B owners must remain unchanged: " + taskRef)
          .isEqualTo(entry.getValue().path("availableBindings"));
      siblingCount++;
    }
    assertThat(siblingCount)
        .as("cross-LOCAL fixture must retain at least one correct sibling B owner")
        .isPositive();
  }

  private static List<ObjectNode> sourceMapRows(ReopenedModulePublication publication) {
    for (VerifiedCanonicalPayload payload : publication.payloads()) {
      if ("ontology-source-map.jsonl".equals(payload.descriptor().fileName())) {
        return OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
      }
    }
    throw new AssertionError("B publication lacks ontology-source-map.jsonl");
  }

  private static Map<String, ObjectNode> sourceMapsByTask(ReopenedModulePublication publication) {
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (ObjectNode row : sourceMapRows(publication)) {
      if (!"SOURCE_MAP".equals(row.path("recordKind").asText())) continue;
      JsonNode sourceMap = row.path("sourceMap");
      assertThat(sourceMap.isObject()).isTrue();
      result.put(row.path("taskRef").asText(), (ObjectNode) sourceMap);
    }
    return result;
  }

  private static AlteredPublication installSwappedBusinessOwnerPublication(
      ReopenedModulePublication original,
      CanonicalModuleArtifactStore modules,
      String targetBusinessTaskRef,
      String targetBindingKey) {
    Map<String, List<ObjectNode>> jsonl = new HashMap<>();
    Map<String, ObjectNode> documents = new HashMap<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      if (payload.descriptor().fileName().endsWith(".jsonl")) {
        jsonl.put(
            payload.descriptor().fileName(),
            OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8()));
      } else {
        ObjectNode document = (ObjectNode) CODEC.parseCanonical(payload.canonicalUtf8());
        document.remove("artifactId");
        document.remove("artifactType");
        documents.put(payload.descriptor().fileName(), document);
      }
    }

    String businessTaskRef = null;
    String referenceTaskRef = null;
    String sourceMapSha256 = null;
    JsonNode originalReferenceOrigin = null;
    ObjectNode alteredSourceMap = null;
    for (ObjectNode row : jsonl.get("ontology-source-map.jsonl")) {
      JsonNode sourceMapNode = row.path("sourceMap");
      if (!(sourceMapNode instanceof ObjectNode sourceMap)) continue;
      JsonNode origins = sourceMap.path("useFirstReferenceOrigins");
      if (!"SOURCE_MAP".equals(row.path("recordKind").asText())
          || !targetBusinessTaskRef.equals(row.path("taskRef").asText())
          || !sourceMap.path("availableBindings").isObject()
          || sourceMap.path("availableBindings").isEmpty()
          || !sourceMap.path("availableBindings").path(targetBindingKey).isObject()
          || !origins.isObject()
          || origins.isEmpty()) {
        continue;
      }
      referenceTaskRef =
          origins.fieldNames().next();
      businessTaskRef = row.path("taskRef").asText();
      originalReferenceOrigin =
          origins.path(referenceTaskRef).deepCopy();
      alteredSourceMap = sourceMap.deepCopy();
      JsonNode binding = alteredSourceMap.path("availableBindings").path(targetBindingKey);
      assertThat(binding.isObject())
          .as("selected published binding must remain an object: " + targetBindingKey)
          .isTrue();
      JsonNode ownerNode = binding.path("owners");
      assertThat(ownerNode.isObject())
          .as("selected published binding owners must remain an object: " + targetBindingKey)
          .isTrue();
      ObjectNode owners =
          (ObjectNode) ownerNode;
      JsonNode sourceOwner = owners.path("SOURCE").deepCopy();
      JsonNode currentOwner = owners.path("CURRENT").deepCopy();
      assertThat(sourceOwner).isNotEqualTo(currentOwner);
      owners.set("SOURCE", currentOwner);
      owners.set("CURRENT", sourceOwner);
      sourceMapSha256 = sha256(alteredSourceMap);
      row.set("sourceMap", alteredSourceMap);
      row.put("sourceMapSha256", sourceMapSha256);
      break;
    }
    assertThat(businessTaskRef).as("B source-map taskRef").isNotBlank();
    assertThat(referenceTaskRef).as("B source-map R origin").isNotBlank();
    assertThat(alteredSourceMap).isNotNull();
    assertThat(originalReferenceOrigin).isNotNull();

    int resultUpdates = 0;
    for (ObjectNode row : jsonl.get("ontology-pair-results.jsonl")) {
      if (businessTaskRef.equals(row.path("outcome").path("taskRef").asText())) {
        row.put("sourceMapSha256", sourceMapSha256);
        resultUpdates++;
      }
    }
    assertThat(resultUpdates).isEqualTo(1);
    ObjectNode catalog = documents.get("ontology-catalog.json");
    int candidateUpdates = 0;
    for (JsonNode candidate : catalog.path("candidateRecords")) {
      if (businessTaskRef.equals(candidate.path("ref").path("taskRef").asText())) {
        ((ObjectNode) candidate).put("sourceMapSha256", sourceMapSha256);
        candidateUpdates++;
      }
    }
    assertThat(candidateUpdates).isGreaterThan(0);

    ObjectNode coverage = documents.get("ontology-coverage.json");
    ObjectNode selectedScope = (ObjectNode) coverage.path("selectedScope");
    ObjectNode scopeBinding = JSON.createObjectNode();
    scopeBinding.put("manifestSha256", catalog.path("manifestSha256").asText());
    scopeBinding.put("scopeReceiptSha256", selectedScope.path("scopeReceiptSha256").asText());
    scopeBinding.put("finalTaskRefsSha256", selectedScope.path("finalTaskRefsSha256").asText());
    scopeBinding.put("stageTaskRefsSha256", selectedScope.path("stageTaskRefsSha256").asText());
    scopeBinding.put("operation", catalog.path("operation").asText());
    scopeBinding.set("readingKind", catalog.path("readingKind").deepCopy());
    scopeBinding.put("stageKind", catalog.path("readingKind").asText());
    scopeBinding.set("prerequisiteRuns", catalog.path("prerequisiteRuns").deepCopy());
    ObjectNode admission = documents.get("ontology-admission.json");
    String alteredCatalogSha256 = sha256(CODEC.encodeCanonical(catalog).copyToByteArray());
    String alteredScopeSha256 = sha256(CODEC.encodeCanonical(scopeBinding).copyToByteArray());
    admission.put("catalogSha256", alteredCatalogSha256);
    admission.put("scopeSha256", alteredScopeSha256);
    assertThat(admission.path("catalogSha256").asText()).isEqualTo(alteredCatalogSha256);
    assertThat(admission.path("scopeSha256").asText()).isEqualTo(alteredScopeSha256);

    List<CanonicalModulePayload> payloads = new ArrayList<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      String fileName = payload.descriptor().fileName();
      if (fileName.endsWith(".jsonl")) {
        payloads.add(
            OntologyPublicationSupport.jsonlPayload(
                modules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                jsonl.get(fileName)));
      } else {
        payloads.add(
            OntologyPublicationSupport.standalonePayload(
                modules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                documents.get(fileName)));
      }
    }
    payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    InstalledModulePublication installed =
        modules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run("swapped-business-owner"),
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                original.receipt().moduleVersion(),
                original.receipt().upstreamArtifacts(),
                original.receipt().controls(),
                original.receipt().status(),
                original.receipt().gapRefs(),
                payloads));
    return new AlteredPublication(
        installed.reference(),
        businessTaskRef,
        referenceTaskRef,
        sourceMapSha256,
        alteredSourceMap,
        originalReferenceOrigin);
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode result = JSON.createArrayNode();
    values.forEach(result::add);
    return result;
  }

  private static String canonicalSha256(JsonNode value) {
    return sha256(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static String sha256(JsonNode value) {
    return sha256(CODEC.encodeCanonical(value).copyToByteArray());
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

  private static AnalysisRunId run(String value) {
    return AnalysisRunId.parse("analysis-run:" + sha256(value));
  }

  record AuthenticScopedPublication(
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      ModulePublicationReference referenceCheckpoint,
      ModulePublicationReference businessCheckpoint,
      Map<String, OntologyUsePublishedOutcome> referenceOutcomes,
      Map<String, OntologyUsePublishedOutcome> businessOutcomes,
      OntologyRunInputs.PrerequisiteRun referencePrior,
      List<OntologyRunInputs.PrerequisiteRun> businessPriors) {}

  private record AliasSwapTarget(
      String referenceTaskRef,
      String businessTaskRef,
      String bindingKey,
      String sceneKey,
      String sourceAlias,
      String currentAlias,
      OntologyRecordRef sourceRef,
      OntologyRecordRef currentRef,
      OntologyRecordRef relationRef,
      OntologyUsePublishedOutcome referenceOutcome,
      OntologyUsePublishedOutcome businessOutcome) {}

  private record AlteredPublication(
      ModulePublicationReference reference,
      String businessTaskRef,
      String referenceTaskRef,
      String sourceMapSha256,
      ObjectNode sourceMap,
      JsonNode originalReferenceOrigin) {}

  private record SourceBindingCandidate(String businessTaskRef, String bindingKey) {}

  private static final class CrossSameLocalReferenceProvider implements StructuredModelProvider {
    private static final ModelRuntimeIdentityV1 RUNTIME =
        new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    private final Map<String, PreparedOntologyUseRequest> preparedByTask;
    private final AtomicInteger crossedScenes = new AtomicInteger();

    private CrossSameLocalReferenceProvider(Map<String, PreparedOntologyUseRequest> preparedByTask) {
      this.preparedByTask = Map.copyOf(preparedByTask);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request,
        java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
      PreparedOntologyUseRequest prepared = preparedByTask.get(request.taskId());
      if (prepared == null || !prepared.request().equals(request)
          || prepared.packet().task().kind() != OntologyUseKind.REFERENCE) {
        throw new AssertionError("R fixture request differs from its actual scoped preparation");
      }
      String variant = prepared.packet().task().recipe().path("kindVariant").asText();
      ObjectNode answer =
          switch (variant) {
            case "SOURCE_SELECTION" -> OntologyScopedReferenceValidationTest.sourceResponse(prepared);
            case "GENERAL_LINK" ->
                OntologyScopedReferenceValidationTest.generalNoLinkResponseFromVisibleInput(prepared);
            default -> throw new AssertionError("unsupported actual R kindVariant: " + variant);
          };
      if ("SOURCE_SELECTION".equals(variant)) {
        ObjectNode input = prepared.packet().input();
        String selectedScene = null;
        String sourceAlias = null;
        String currentAlias = null;
        var scenes = input.path("fixedComparisons").fields();
        while (scenes.hasNext()) {
          var scene = scenes.next();
          JsonNode fixed = scene.getValue();
          if (!fixed.path("candidateTask").equals(fixed.path("currentTask"))
              || fixed.path("candidateDefinitions").size() < 2
              || fixed.path("currentDefinitions").size() < 2) continue;
          String candidateSource = fixed.path("candidateDefinitions").path(0).asText();
          String candidateCurrent = fixed.path("currentDefinitions").path(1).asText();
          if (candidateSource.isBlank() || candidateCurrent.isBlank()
              || candidateSource.equals(candidateCurrent)) continue;
          JsonNode sourceRef = input.path("entityCatalog").path(candidateSource);
          JsonNode currentRef = input.path("entityCatalog").path(candidateCurrent);
          if (!sourceRef.isObject() || !currentRef.isObject() || sourceRef.equals(currentRef)) continue;
          selectedScene = scene.getKey();
          sourceAlias = candidateSource;
          currentAlias = candidateCurrent;
          break;
        }
        if (selectedScene != null) {
          var fixedScenes = input.path("fixedComparisons").fields();
          while (fixedScenes.hasNext()) {
            var scene = fixedScenes.next();
            ObjectNode comparison = (ObjectNode) answer.path("comparisons").path(scene.getKey());
            ArrayNode bindings = (ArrayNode) comparison.path("bindings");
            if (!selectedScene.equals(scene.getKey())) {
              bindings.removeAll();
              comparison.path("sourceMatches").forEach(match ->
                  ((ObjectNode) match).put("matchesSelectedSource", "UNRESOLVED"));
              continue;
            }
            JsonNode sourceRef = input.path("entityCatalog").path(sourceAlias);
            JsonNode currentRef = input.path("entityCatalog").path(currentAlias);
            ObjectNode firstBinding = (ObjectNode) bindings.path(0);
            ObjectNode relation = requiredObject(firstBinding, "relation");
            firstBinding.put("currentEntityKey", currentAlias);
            relation.set("fromEntityRef", sourceRef.deepCopy());
            relation.set("toEntityRef", currentRef.deepCopy());
            while (bindings.size() > 1) bindings.remove(bindings.size() - 1);
            var matches = comparison.path("sourceMatches").fields();
            while (matches.hasNext()) {
              var match = matches.next();
              if (!sourceAlias.equals(match.getKey())) {
                ((ObjectNode) match.getValue()).put("matchesSelectedSource", "UNRESOLVED");
              }
            }
            crossedScenes.incrementAndGet();
          }
        }
      }
      var response = CODEC.encodeCanonical(answer);
      rawObserver.accept(StructuredModelRawCapture.fromActual(response));
      return new StructuredModelResponse(response, RUNTIME);
    }

    int crossedScenes() {
      return crossedScenes.get();
    }
  }

  private static final class ComputationProvider implements StructuredModelProvider {
    private static final ModelRuntimeIdentityV1 RUNTIME =
        new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    private final Map<String, PreparedOntologyUseRequest> preparedByTask;

    private ComputationProvider(Map<String, PreparedOntologyUseRequest> preparedByTask) {
      this.preparedByTask = Map.copyOf(preparedByTask);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request,
        java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
      PreparedOntologyUseRequest prepared = preparedByTask.get(request.taskId());
      if (prepared == null
          || !prepared.request().equals(request)
          || prepared.packet().task().kind() != OntologyUseKind.COMPUTATION) {
        throw new AssertionError("C fixture request differs from its actual scoped preparation");
      }
      var response = CODEC.encodeCanonical(OntologyUseP06Fixture.validResponse(prepared));
      rawObserver.accept(StructuredModelRawCapture.fromActual(response));
      return new StructuredModelResponse(response, RUNTIME);
    }
  }

  private static final class BusinessProvider implements StructuredModelProvider {
    private static final ModelRuntimeIdentityV1 RUNTIME =
        new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    private final Map<String, PreparedOntologyUseRequest> preparedByTask;

    private BusinessProvider(Map<String, PreparedOntologyUseRequest> preparedByTask) {
      this.preparedByTask = Map.copyOf(preparedByTask);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request, java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
      PreparedOntologyUseRequest prepared = preparedByTask.get(request.taskId());
      if (prepared == null
          || !prepared.request().equals(request)
          || prepared.packet().task().kind() != OntologyUseKind.BUSINESS_BINDING) {
        throw new AssertionError("B fixture request differs from its actual scoped preparation");
      }
      String kindVariant = prepared.packet().input().path("task").path("kindVariant").asText();
      if (!"SOURCE_SELECTION".equals(kindVariant) && !"GENERAL_LINK".equals(kindVariant)) {
        throw new AssertionError("unsupported actual B kindVariant: " + kindVariant);
      }
      var response = CODEC.encodeCanonical(OntologyScopedBindingValidationTest.businessV2Response(prepared));
      rawObserver.accept(StructuredModelRawCapture.fromActual(response));
      return new StructuredModelResponse(response, RUNTIME);
    }
  }
}
