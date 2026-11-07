package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** RED contract for reusing one Reader-verified v2 refinement baseline in the same execution. */
class OntologyRefinementVerifiedBaselineReuseTest {
  private static final AnalysisRunId RUN =
      AnalysisRunId.parse("analysis-run:" + "1".repeat(64));
  private static final int MAX_BYTES = 16 * 1024 * 1024;

  @Test
  void verifiedBaselinePublishesV3WithOneV2ReopenAndTheV2UpstreamReceipt() throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-reuse-"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore delegate =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      ReopenedModulePublication v2 = delegate.reopen(prepared.v2Checkpoint());
      CountingV2Store countedBase = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);

      OntologyArtifactReader reader =
          new OntologyArtifactReader(outputModules, steps, countedBase);
      OpenedBaseline opened =
          openRefinementBase(
              reader,
              prepared.v2Checkpoint(),
              prepared.sourceBasis(),
              prepared.input().scope(),
              prepared.input().budget());

      assertThat(opened.input()).isInstanceOf(OntologyRefinementInput.class);
      assertThat(((OntologyRefinementInput) opened.input()).sourceBasis())
          .isEqualTo(prepared.input().sourceBasis());
      assertThat(opened.binding()).isNotNull();

      OntologyPublication publication =
          publishRefinedWithBinding(
              countedBase,
              steps,
              outputModules,
              controls,
              prepared.input(),
              prepared.effectiveCatalog(),
              opened.binding());
      ReopenedModulePublication v3 = outputModules.reopen(publication.checkpoint());

      assertThat(countedBase.v2ReopenCount())
          .as("Reader verification plus binding-aware Publisher must reopen v2 once")
          .isEqualTo(1);
      assertThat(v3.receipt().moduleVersion()).isEqualTo("v3");
      assertThat(v3.receipt().upstreamArtifacts())
          .containsExactlyInAnyOrderElementsOf(
              v2.receipt().payloadArtifacts().stream()
                  .map(descriptor -> new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                  .toList());
      VerifiedCanonicalPayload refinementLog =
          v3.payloads().stream()
              .filter(
                  payload ->
                      OntologyCatalogPublisher.REFINEMENT_FILE.equals(
                          payload.descriptor().fileName()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("v3 publication omitted refinement log"));
      assertThat(new String(refinementLog.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
          .contains("SYNTHETIC_PRIVATE_RAW_BYTES");
    }
  }

  @Test
  void publisherRejectsARefinementBindingOwnedByAnotherStoreWithoutOpeningOrInstallingV3()
      throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-owner-"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore delegate =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CountingV2Store readerOwner = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CountingV2Store publisherOwner = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      InstallObservingStore outputModules =
          new InstallObservingStore(OntologyP09StorageFixture.moduleStore(handle, outputPolicies));

      OpenedBaseline opened =
          openRefinementBase(
              new OntologyArtifactReader(outputModules, steps, readerOwner),
              prepared.v2Checkpoint(),
              prepared.sourceBasis(),
              prepared.input().scope(),
              prepared.input().budget());

      assertThat(readerOwner.v2ReopenCount()).isEqualTo(1);
      assertThatThrownBy(
              () ->
                  publishRefinedWithBinding(
                      publisherOwner,
                      steps,
                      outputModules,
                      controls,
                      prepared.input(),
                      prepared.effectiveCatalog(),
                      opened.binding()))
          .isInstanceOf(RuntimeException.class);
      assertThat(publisherOwner.v2ReopenCount())
          .as("a binding owned by another store must be rejected before v2 reopen")
          .isZero();
      assertThat(outputModules.installCount())
          .as("an owner mismatch must not install a v3 publication")
          .isZero();
    }
  }

  @Test
  void separatePublicReaderCallStillFreshlyReopensAndRejectsTamperedV3AfterBinding()
      throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-fresh-read-"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);

      OpenedBaseline opened =
          openRefinementBase(
              new OntologyArtifactReader(outputModules, steps, baseModules),
              prepared.v2Checkpoint(),
              prepared.sourceBasis(),
              prepared.input().scope(),
              prepared.input().budget());
      OntologyPublication publication =
          publishRefinedWithBinding(
              baseModules,
              steps,
              outputModules,
              controls,
              prepared.input(),
              prepared.effectiveCatalog(),
              opened.binding());

      TamperingStore tamperedOutput = new TamperingStore(outputModules);
      tamperedOutput.tamperNextReopen();
      OntologyArtifactReader freshReader =
          new OntologyArtifactReader(tamperedOutput, steps, baseModules);

      assertThatThrownBy(
              () ->
                  freshReader.read(
                      publication.checkpoint().address().runId(),
                      publication.checkpoint(),
                      org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                      MAX_BYTES))
          .isInstanceOf(RuntimeException.class);
      assertThat(tamperedOutput.reopenCount())
          .as("a separate public read must freshly reopen the v3 publication")
          .isEqualTo(1);
    }
  }

  @Test
  void legacyFourArgumentPublisherFreshlyReopensV2ForEveryCall() throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-legacy-fresh-"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore delegate =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CountingV2Store countedBase = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      OntologyCatalogPublisher publisher =
          new OntologyCatalogPublisher(countedBase, steps, outputModules, controls);

      OntologyPublication first =
          publisher.publishRefined(RUN, controls, prepared.input(), prepared.effectiveCatalog());
      ReopenedModulePublication firstV3 = outputModules.reopen(first.checkpoint());
      int afterFirst = countedBase.v2ReopenCount();

      OntologyPublication second =
          publisher.publishRefined(RUN, controls, prepared.input(), prepared.effectiveCatalog());
      ReopenedModulePublication secondV3 = outputModules.reopen(second.checkpoint());
      int afterSecond = countedBase.v2ReopenCount();

      assertThat(afterFirst).isGreaterThan(0);
      assertThat(afterSecond).isGreaterThan(afterFirst);
      assertThat(firstV3.receipt().moduleVersion()).isEqualTo("v3");
      assertThat(secondV3.receipt().moduleVersion()).isEqualTo("v3");
    }
  }

  @Test
  void publisherRejectsSourceBasisDriftBeforeReopeningOrInstallingV3() throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-source-drift-"));
    OntologyRefinementInput driftedInput = sourceBasisDriftedInput(prepared.input());

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore delegate =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CountingV2Store countedBase = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      InstallObservingStore outputModules =
          new InstallObservingStore(OntologyP09StorageFixture.moduleStore(handle, outputPolicies));

      OpenedBaseline opened =
          openRefinementBase(
              new OntologyArtifactReader(outputModules, steps, countedBase),
              prepared.v2Checkpoint(),
              prepared.sourceBasis(),
              prepared.input().scope(),
              prepared.input().budget());

      assertThat(countedBase.v2ReopenCount()).isEqualTo(1);
      assertThatThrownBy(
              () ->
                  publishRefinedWithBinding(
                      countedBase,
                      steps,
                      outputModules,
                      controls,
                      driftedInput,
                      prepared.effectiveCatalog(),
                      opened.binding()))
          .isInstanceOf(RuntimeException.class);
      assertThat(countedBase.v2ReopenCount())
          .as("source-basis drift must be rejected before another v2 reopen")
          .isEqualTo(1);
      assertThat(outputModules.installCount())
          .as("source-basis drift must not install a v3 publication")
          .isZero();
    }
  }

  @Test
  void publisherRejectsScopeFingerprintDriftBeforeReopeningOrInstallingV3() throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-scope-drift-"));
    OntologyRefinementInput driftedInput = scopeFingerprintDriftedInput(prepared.input());

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore delegate =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CountingV2Store countedBase = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      InstallObservingStore outputModules =
          new InstallObservingStore(OntologyP09StorageFixture.moduleStore(handle, outputPolicies));

      OpenedBaseline opened =
          openRefinementBase(
              new OntologyArtifactReader(outputModules, steps, countedBase),
              prepared.v2Checkpoint(),
              prepared.sourceBasis(),
              prepared.input().scope(),
              prepared.input().budget());

      assertThat(countedBase.v2ReopenCount()).isEqualTo(1);
      assertThatThrownBy(
              () ->
                  publishRefinedWithBinding(
                      countedBase,
                      steps,
                      outputModules,
                      controls,
                      driftedInput,
                      prepared.effectiveCatalog(),
                      opened.binding()))
          .isInstanceOf(RuntimeException.class);
      assertThat(countedBase.v2ReopenCount())
          .as("scope drift must be rejected before another v2 reopen")
          .isEqualTo(1);
      assertThat(outputModules.installCount())
          .as("scope drift must not install a v3 publication")
          .isZero();
    }
  }

  @Test
  void publisherRejectsCompleteBaseCheckpointMetadataDriftBeforeReopeningOrInstallingV3()
      throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-checkpoint-drift-"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore delegate =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CountingV2Store countedBase = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      InstallObservingStore outputModules =
          new InstallObservingStore(OntologyP09StorageFixture.moduleStore(handle, outputPolicies));

      OpenedBaseline opened =
          openRefinementBase(
              new OntologyArtifactReader(outputModules, steps, countedBase),
              prepared.v2Checkpoint(),
              prepared.sourceBasis(),
              prepared.input().scope(),
              prepared.input().budget());

      assertThat(countedBase.v2ReopenCount()).isEqualTo(1);
      OntologyRefinementInput driftedInput = baseCheckpointSelectionDriftedInput(prepared.input());
      assertThat(driftedInput.toJson().path("sourceBasis"))
          .isEqualTo(prepared.input().toJson().path("sourceBasis"));
      assertThat(driftedInput.toJson().path("scope"))
          .isEqualTo(prepared.input().toJson().path("scope"));
      assertThat(driftedInput.toJson().at("/baseCheckpoint/catalogCheckpoint"))
          .isEqualTo(prepared.input().toJson().at("/baseCheckpoint/catalogCheckpoint"));

      assertThatThrownBy(
              () ->
                  publishRefinedWithBinding(
                      countedBase,
                      steps,
                      outputModules,
                      controls,
                      driftedInput,
                      prepared.effectiveCatalog(),
                      opened.binding()))
          .isInstanceOf(RuntimeException.class);
      assertThat(countedBase.v2ReopenCount())
          .as("complete base-checkpoint metadata drift must be rejected before another v2 reopen")
          .isEqualTo(1);
      assertThat(outputModules.installCount())
          .as("base-checkpoint metadata drift must not install a v3 publication")
          .isZero();
    }
  }

  @Test
  void publisherAcceptsBudgetMaxStartsChangeWithoutReopeningVerifiedV2() throws Exception {
    Prepared prepared = prepared(Files.createTempDirectory("ontology-baseline-budget-variant-"));
    OntologyRefinementInput budgetVariant = budgetMaxStartsVariant(prepared.input());
    OntologyRefinementInput.EffectiveCatalog budgetCatalog =
        effectiveCatalogBoundTo(budgetVariant);
    assertThat(budgetVariant.budget().maxStarts()).isEqualTo(7);
    assertThat(budgetVariant.budget().maxConcurrency()).isEqualTo(2);
    assertThat(budgetVariant.budget().usedStarts()).isZero();

    try (RunStoreHandle handle = RunStoreBootstrap.open(prepared.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore delegate =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CountingV2Store countedBase = new CountingV2Store(delegate, prepared.v2Checkpoint());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      InstallObservingStore outputModules =
          new InstallObservingStore(OntologyP09StorageFixture.moduleStore(handle, outputPolicies));

      OpenedBaseline opened =
          openRefinementBase(
              new OntologyArtifactReader(outputModules, steps, countedBase),
              prepared.v2Checkpoint(),
              prepared.sourceBasis(),
              prepared.input().scope(),
              prepared.input().budget());

      assertThat(countedBase.v2ReopenCount()).isEqualTo(1);
      OntologyPublication publication =
          publishRefinedWithBinding(
              countedBase,
              steps,
              outputModules,
              controls,
              budgetVariant,
              budgetCatalog,
              opened.binding());
      ReopenedModulePublication v3 = outputModules.reopen(publication.checkpoint());

      assertThat(countedBase.v2ReopenCount())
          .as("a budget-only input change must reuse the verified v2 baseline")
          .isEqualTo(1);
      assertThat(outputModules.installCount()).isEqualTo(1);
      assertThat(v3.receipt().moduleVersion()).isEqualTo("v3");
    }
  }

  private static OntologyRefinementInput sourceBasisDriftedInput(
      OntologyRefinementInput input) {
    ObjectNode wire = input.toJson();
    String driftedSnapshot = "snapshot:" + "3".repeat(64);
    wire.with("sourceBasis").with("snapshotId").put("value", driftedSnapshot);
    wire
        .with("sourceBasis")
        .with("preparedSource")
        .with("sourceVersionId")
        .put("value", driftedSnapshot);
    return OntologyRefinementInput.reopen(wire);
  }

  private static OntologyRefinementInput scopeFingerprintDriftedInput(
      OntologyRefinementInput input) {
    ObjectNode wire = input.toJson();
    wire.with("scope").put("fingerprint", "p09-canonical-base-t07-scope-drift");
    return OntologyRefinementInput.reopen(wire);
  }

  private static OntologyRefinementInput baseCheckpointSelectionDriftedInput(
      OntologyRefinementInput input) {
    ObjectNode wire = input.toJson();
    wire.with("baseCheckpoint").with("selection").put("fixtureKind", "DRIFTED_SELECTION");
    return OntologyRefinementInput.reopen(wire);
  }

  private static OntologyRefinementInput budgetMaxStartsVariant(OntologyRefinementInput input) {
    ObjectNode wire = input.toJson();
    wire.with("budget").put("maxStarts", 7);
    return OntologyRefinementInput.reopen(wire);
  }

  private static OntologyRefinementInput.EffectiveCatalog effectiveCatalogBoundTo(
      OntologyRefinementInput input) throws Exception {
    ObjectNode catalogWire =
        (ObjectNode)
            invokeNamed(
                OntologyRefinementCanonicalStoreTest.class, "effectiveCatalogWire", input);
    ObjectNode inputWire = input.toJson();
    catalogWire.set("sourceBasis", inputWire.path("sourceBasis").deepCopy());
    catalogWire.set("scope", inputWire.path("scope").deepCopy());
    catalogWire.set("baseCheckpoint", inputWire.path("baseCheckpoint").deepCopy());
    catalogWire.set("rawArtifacts", inputWire.path("rawArtifacts").deepCopy());
    return
        (OntologyRefinementInput.EffectiveCatalog)
            invokeNamed(
                OntologyRefinementCanonicalStoreTest.class, "effectiveCatalog", catalogWire);
  }

  private static Prepared prepared(Path root) throws Exception {
    Object base =
        invokeStatic(
            OntologyRefinementCanonicalStoreTest.class,
            "publishCanonicalBase",
            new Class<?>[] {Path.class},
            root);
    OntologyRefinementInput input =
        (OntologyRefinementInput)
            invokeNamed(OntologyRefinementCanonicalStoreTest.class, "refinementInput", base);
    ObjectNode effectiveWire =
        (ObjectNode)
            invokeNamed(
                OntologyRefinementCanonicalStoreTest.class, "effectiveCatalogWire", input);
    OntologyRefinementInput.EffectiveCatalog effectiveCatalog =
        (OntologyRefinementInput.EffectiveCatalog)
            invokeNamed(
                OntologyRefinementCanonicalStoreTest.class,
                "effectiveCatalog",
                effectiveWire);
    return new Prepared(
        (Path) invokeAccessor(base, "storeRoot"),
        (ModulePublicationReference) invokeAccessor(base, "catalogCheckpoint"),
        (SelectedSourceBasis) invokeAccessor(base, "sourceBasis"),
        input,
        effectiveCatalog);
  }

  private static CanonicalArtifactPolicyRegistry refinementPolicies() throws Exception {
    return
        (CanonicalArtifactPolicyRegistry)
            invokeStatic(
                OntologyRefinementCanonicalStoreTest.class,
                "refinementPolicies",
                new Class<?>[0]);
  }

  private static OpenedBaseline openRefinementBase(
      OntologyArtifactReader reader,
      ModulePublicationReference checkpoint,
      SelectedSourceBasis sourceBasis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget)
      throws Exception {
    Method method;
    try {
      method =
          reader
              .getClass()
              .getMethod(
                  "openRefinementBase",
                  ModulePublicationReference.class,
                  SelectedSourceBasis.class,
                  OntologyRefinementInput.Scope.class,
                  OntologyRefinementInput.Budget.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing approved API: OntologyArtifactReader.openRefinementBase(checkpoint, expectedBasis, scope, budget)",
          missing);
    }
    Object opened =
        invoke(
            method,
            reader,
            checkpoint,
            sourceBasis,
            scope,
            budget);
    if (opened == null) {
      throw new AssertionError("openRefinementBase must return both input and binding");
    }
    Object input = invokeAccessor(opened, "input");
    Object binding = invokeAccessor(opened, "binding");
    if (!(input instanceof OntologyRefinementInput)) {
      throw new AssertionError("openRefinementBase input() must return OntologyRefinementInput");
    }
    if (binding == null) {
      throw new AssertionError("openRefinementBase binding() must return a verified binding");
    }
    return new OpenedBaseline(input, binding);
  }

  private static OntologyPublication publishRefinedWithBinding(
      CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore inputSteps,
      CanonicalModuleArtifactStore outputModules,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog,
      Object binding)
      throws Exception {
    Method method =
        Arrays.stream(OntologyCatalogPublisher.class.getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals("publishRefined"))
            .filter(candidate -> candidate.getParameterCount() == 5)
            .filter(
                candidate -> {
                  Class<?>[] types = candidate.getParameterTypes();
                  return types[0] == AnalysisRunId.class
                      && types[1] == ArtifactControls.class
                      && types[2] == OntologyRefinementInput.class
                      && types[3] == OntologyRefinementInput.EffectiveCatalog.class
                      && types[4].isAssignableFrom(binding.getClass());
                })
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "missing approved API: OntologyCatalogPublisher.publishRefined(runId, controls, input, effectiveCatalog, binding)"));
    method.setAccessible(true);
    Object publisher =
        new OntologyCatalogPublisher(inputModules, inputSteps, outputModules, controls);
    Object result =
        invoke(method, publisher, RUN, controls, input, effectiveCatalog, binding);
    if (!(result instanceof OntologyPublication publication)) {
      throw new AssertionError(
          "binding-aware publishRefined must return OntologyPublication, got "
              + (result == null ? "null" : result.getClass().getName()));
    }
    return publication;
  }

  private static Object invokeNamed(Class<?> owner, String name, Object argument) throws Exception {
    for (Method method : owner.getDeclaredMethods()) {
      if (method.getName().equals(name)
          && method.getParameterCount() == 1
          && method.getParameterTypes()[0].isAssignableFrom(argument.getClass())) {
        method.setAccessible(true);
        return invoke(method, null, argument);
      }
    }
    throw new AssertionError("missing existing fixture helper: " + owner.getSimpleName() + "." + name);
  }

  private static Object invokeStatic(
      Class<?> owner, String name, Class<?>[] parameterTypes, Object... arguments) throws Exception {
    Method method = owner.getDeclaredMethod(name, parameterTypes);
    method.setAccessible(true);
    return invoke(method, null, arguments);
  }

  private static Object invokeAccessor(Object target, String name) throws Exception {
    Method method;
    try {
      method = target.getClass().getDeclaredMethod(name);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing required accessor " + name + " on " + target.getClass().getName(), missing);
    }
    method.setAccessible(true);
    return invoke(method, target);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("reflective refinement operation failed", cause);
    }
  }

  private record Prepared(
      Path storeRoot,
      ModulePublicationReference v2Checkpoint,
      SelectedSourceBasis sourceBasis,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog) {}

  private record OpenedBaseline(Object input, Object binding) {}

  private static final class CountingV2Store implements CanonicalModuleArtifactStore {
    private final CanonicalModuleArtifactStore delegate;
    private final ModulePublicationReference v2Checkpoint;
    private int v2ReopenCount;

    private CountingV2Store(
        CanonicalModuleArtifactStore delegate, ModulePublicationReference v2Checkpoint) {
      this.delegate = delegate;
      this.v2Checkpoint = v2Checkpoint;
    }

    int v2ReopenCount() {
      return v2ReopenCount;
    }

    @Override
    public InstalledModulePublication install(ModuleInstallRequest request) {
      return delegate.install(request);
    }

    @Override
    public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
      return delegate.resolveArtifactPolicy(key);
    }

    @Override
    public ReopenedModulePublication reopen(ModulePublicationReference reference) {
      if (v2Checkpoint.equals(reference)) {
        v2ReopenCount++;
      }
      return delegate.reopen(reference);
    }
  }

  private static final class InstallObservingStore implements CanonicalModuleArtifactStore {
    private final CanonicalModuleArtifactStore delegate;
    private int installCount;

    private InstallObservingStore(CanonicalModuleArtifactStore delegate) {
      this.delegate = delegate;
    }

    int installCount() {
      return installCount;
    }

    @Override
    public InstalledModulePublication install(ModuleInstallRequest request) {
      installCount++;
      return delegate.install(request);
    }

    @Override
    public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
      return delegate.resolveArtifactPolicy(key);
    }

    @Override
    public ReopenedModulePublication reopen(ModulePublicationReference reference) {
      return delegate.reopen(reference);
    }
  }

  private static final class TamperingStore implements CanonicalModuleArtifactStore {
    private final CanonicalModuleArtifactStore delegate;
    private int reopenCount;
    private boolean tamperNext;

    private TamperingStore(CanonicalModuleArtifactStore delegate) {
      this.delegate = delegate;
    }

    int reopenCount() {
      return reopenCount;
    }

    void tamperNextReopen() {
      tamperNext = true;
    }

    @Override
    public InstalledModulePublication install(ModuleInstallRequest request) {
      return delegate.install(request);
    }

    @Override
    public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
      return delegate.resolveArtifactPolicy(key);
    }

    @Override
    public ReopenedModulePublication reopen(ModulePublicationReference reference) {
      reopenCount++;
      ReopenedModulePublication publication = delegate.reopen(reference);
      if (!tamperNext) {
        return publication;
      }
      tamperNext = false;
      List<VerifiedCanonicalPayload> payloads = new ArrayList<>(publication.payloads());
      boolean replaced = false;
      for (int index = 0; index < payloads.size(); index++) {
        VerifiedCanonicalPayload payload = payloads.get(index);
        if (OntologyCatalogPublisher.CATALOG_FILE.equals(payload.descriptor().fileName())) {
          payloads.set(
              index,
              new VerifiedCanonicalPayload(
                  payload.descriptor(), ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8))));
          replaced = true;
          break;
        }
      }
      if (!replaced) {
        throw new AssertionError("v3 publication did not contain the catalog payload");
      }
      return new ReopenedModulePublication(publication.reference(), publication.receipt(), payloads);
    }
  }
}
