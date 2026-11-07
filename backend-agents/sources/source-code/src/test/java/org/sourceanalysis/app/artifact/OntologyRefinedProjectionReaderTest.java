package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogRenderer;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;

class OntologyRefinedProjectionReaderTest {
  private static final int MAX_BYTES = 16 * 1024 * 1024;
  private static final String PRIVATE_RAW = "SYNTHETIC_PRIVATE_RAW_BYTES";
  private static final String MODEL_RAW = "SYNTHETIC_NEW_MODEL_RAW";
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @TempDir Path temporaryDirectory;

  @Test
  void projectionReadMatchesFullReopenAndRenderedReadsUseIt() throws Exception {
    Method projection = projectionMethod();
    Published published = publishV3(temporaryDirectory.resolve("valid-projection"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(published.storeRoot())) {
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, refinementPolicies());
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      OntologyArtifactReader reader =
          new OntologyArtifactReader(outputModules, steps, baseModules);
      ReopenedModulePublication reopened = outputModules.reopen(published.checkpoint());

      OntologyRefinementInput.EffectiveCatalog full =
          reader.reopenRefined(published.checkpoint());
      OntologyRefinementInput.EffectiveCatalog projectionValue =
          invokeProjection(projection, reader, published.checkpoint(), reopened);
      ObjectNode fullWire = full.toJson();
      ObjectNode projectionWire = projectionValue.toJson();

      assertThat(fullWire.path("rawArtifacts").size()).isEqualTo(2);
      assertThat(fullWire.at("/rawArtifacts/0/rawBytes").asText()).isEqualTo(PRIVATE_RAW);
      assertThat(fullWire.at("/rawArtifacts/1/rawBytes").asText()).isEqualTo(MODEL_RAW);
      assertThat(projectionWire.path("rawArtifacts").isArray()).isTrue();
      assertThat(projectionWire.path("rawArtifacts").size()).isZero();
      ObjectNode fullWithoutRaw = fullWire.deepCopy();
      ObjectNode projectionWithoutRaw = projectionWire.deepCopy();
      fullWithoutRaw.remove("rawArtifacts");
      projectionWithoutRaw.remove("rawArtifacts");
      assertThat(projectionWithoutRaw)
          .as("projection retains all fields and ordered business arrays, without raw text")
          .isEqualTo(fullWithoutRaw);

      ArtifactView html =
          reader.read(
              published.runId(),
              published.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
              MAX_BYTES);
      ArtifactView markdown =
          reader.read(
              published.runId(),
              published.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN,
              MAX_BYTES);
      OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
      assertThat(html.contentUtf8()).isEqualTo(renderer.htmlRefined(full));
      assertThat(markdown.contentUtf8()).isEqualTo(renderer.markdownRefined(full));
      assertThat(html.contentUtf8()).doesNotContain(PRIVATE_RAW, MODEL_RAW);
      assertThat(markdown.contentUtf8()).doesNotContain(PRIVATE_RAW, MODEL_RAW);
    }
  }

  @Test
  void projectionReaderRejectsLateCanonicalCorruptionAfterValidStoreReopen() throws Exception {
    Method projection = projectionMethod();
    Published published = publishV3(temporaryDirectory.resolve("corruption-projection"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(published.storeRoot())) {
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, refinementPolicies());
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      OntologyArtifactReader reader =
          new OntologyArtifactReader(outputModules, steps, baseModules);
      ReopenedModulePublication valid = outputModules.reopen(published.checkpoint());
      assertThat(reader.reopenRefined(published.checkpoint()).toJson()).isNotNull();
      assertThat(invokeProjection(projection, reader, published.checkpoint(), valid).toJson())
          .isNotNull();

      List<Corruption> corruptions =
          List.of(
              new Corruption(
                  "late raw row without updated rawArtifactSha256",
                  OntologyCatalogPublisher.REFINEMENT_FILE,
                  payload ->
                      mutateJsonl(
                          payload,
                          rows -> {
                            assertThat(rows).hasSizeGreaterThan(2);
                            ObjectNode row = rows.get(2);
                            assertThat(row.path("recordKind").asText()).isEqualTo("RAW_ARTIFACT");
                            ((ObjectNode) row.get("rawArtifact")).put("rawBytes", "TAMPERED_LATE_RAW");
                          })),
              new Corruption(
                  "late decision-address hash",
                  OntologyCatalogPublisher.REFINEMENT_FILE,
                  payload ->
                      mutateJsonl(
                          payload,
                          rows -> {
                            ObjectNode row = rows.get(rows.size() - 1);
                            assertThat(row.path("recordKind").asText())
                                .isEqualTo("DECISION_ADDRESS");
                            row.put("decisionSha256", "0".repeat(64));
                          })),
              new Corruption(
                  "decision-address count mismatch",
                  OntologyCatalogPublisher.REFINEMENT_FILE,
                  payload ->
                      mutateJsonl(
                          payload,
                          rows -> {
                            ObjectNode context = (ObjectNode) rows.get(0).get("context");
                            context.put(
                                "decisionAddressCount",
                                context.path("decisionAddressCount").asInt() + 1);
                          })),
              new Corruption(
                  "later source-map value hash",
                  OntologyCatalogPublisher.SOURCE_MAP_FILE,
                  payload ->
                      mutateJsonl(
                          payload,
                          rows -> {
                            assertThat(rows).as("fixture must have multiple source-map rows").hasSizeGreaterThan(2);
                            ObjectNode row = rows.get(rows.size() - 1);
                            assertThat(row.path("recordKind").asText()).isEqualTo("SOURCE_MAP");
                            ((ObjectNode) row.get("value")).put("lateTamper", true);
                          })),
              new Corruption(
                  "duplicate later source-map ref",
                  OntologyCatalogPublisher.SOURCE_MAP_FILE,
                  payload ->
                      mutateJsonl(
                          payload,
                          rows -> {
                            assertThat(rows).as("fixture must have multiple source-map rows").hasSizeGreaterThan(2);
                            ObjectNode first = rows.get(1);
                            ObjectNode later = rows.get(rows.size() - 1);
                            later.put("ref", first.path("ref").asText());
                          })),
              new Corruption(
                  "wrong source-map header sourceBasis",
                  OntologyCatalogPublisher.SOURCE_MAP_FILE,
                  payload ->
                      mutateJsonl(
                          payload,
                          rows -> {
                            ObjectNode context = (ObjectNode) rows.get(0).get("context");
                            ObjectNode basis = (ObjectNode) context.get("sourceBasis");
                            ObjectNode snapshot = (ObjectNode) basis.get("snapshotId");
                            assertThat(snapshot).isNotNull();
                            snapshot.put("value", "snapshot:" + "f".repeat(64));
                          })),
              new Corruption(
                  "wrong sourceMapCount",
                  OntologyCatalogPublisher.SOURCE_MAP_FILE,
                  payload ->
                      mutateJsonl(
                          payload,
                          rows -> {
                            ObjectNode context = (ObjectNode) rows.get(0).get("context");
                            context.put("sourceMapCount", context.path("sourceMapCount").asInt() + 1);
                          })),
              new Corruption(
                  "wrong coverage source-map count",
                  OntologyCatalogPublisher.COVERAGE_FILE,
                  payload ->
                      mutateJson(
                          payload,
                          document -> {
                            ObjectNode counts = (ObjectNode) document.get("counts");
                            counts.put("sourceMaps", counts.path("sourceMaps").asInt() + 1);
                          })));

      for (Corruption corruption : corruptions) {
        ReopenedModulePublication tampered = tamper(valid, corruption);
        assertThat(tampered.reference()).isEqualTo(valid.reference());
        assertThat(tampered.receipt()).isEqualTo(valid.receipt());
        assertThatThrownBy(
                () -> invokeProjection(projection, reader, published.checkpoint(), tampered))
            .as("Reader must reject %s after the real store accepted the original payload", corruption.name())
            .isInstanceOf(RuntimeException.class);
      }
    }
  }

  @Test
  void fixturePublishesAndPublicReopenPreservesRawAndLateRows() throws Exception {
    Published published = publishV3(temporaryDirectory.resolve("fixture-reopen"));

    try (RunStoreHandle handle = RunStoreBootstrap.open(published.storeRoot())) {
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, refinementPolicies());
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      OntologyArtifactReader reader =
          new OntologyArtifactReader(outputModules, steps, baseModules);

      ObjectNode reopenedWire = reader.reopenRefined(published.checkpoint()).toJson();
      assertThat(reopenedWire.path("rawArtifacts").size()).isEqualTo(2);
      assertThat(reopenedWire.at("/rawArtifacts/0/rawBytes").asText()).isEqualTo(PRIVATE_RAW);
      assertThat(reopenedWire.at("/rawArtifacts/1/rawBytes").asText()).isEqualTo(MODEL_RAW);

      ReopenedModulePublication reopened = outputModules.reopen(published.checkpoint());
      VerifiedCanonicalPayload refinement =
          reopened.payloads().stream()
              .filter(
                  payload ->
                      OntologyCatalogPublisher.REFINEMENT_FILE.equals(
                          payload.descriptor().fileName()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing refinement fixture payload"));
      List<ObjectNode> refinementRows =
          OntologyPublicationSupport.parseCanonicalJsonl(refinement.canonicalUtf8());
      assertThat(refinementRows)
          .filteredOn(row -> "DECISION_ADDRESS".equals(row.path("recordKind").asText()))
          .as("fixture must publish its structural decision address")
          .hasSize(1);

      VerifiedCanonicalPayload sourceMap =
          reopened.payloads().stream()
              .filter(
                  payload ->
                      OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(
                          payload.descriptor().fileName()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing source-map fixture payload"));
      List<ObjectNode> sourceMapRows =
          OntologyPublicationSupport.parseCanonicalJsonl(sourceMap.canonicalUtf8());
      assertThat(sourceMapRows)
          .as("fixture must preserve a header and at least two real source-map rows")
          .hasSizeGreaterThan(2);
      ObjectNode extraSourceMapRow =
          sourceMapRows.stream()
              .filter(row -> "fixture-extra-source-map".equals(row.path("ref").asText()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing extra source-map row"));
      assertThat(extraSourceMapRow.path("recordKind").asText()).isEqualTo("SOURCE_MAP");
      assertThat(
              sourceMapRows.stream()
                  .filter(
                      row ->
                          "SOURCE_MAP".equals(row.path("recordKind").asText())
                              && !"fixture-extra-source-map".equals(row.path("ref").asText()))
                  .map(row -> row.path("value"))
                  .toList())
          .as("extra row must retain the original source-map value shape on a non-extra row")
          .contains(extraSourceMapRow.path("value"));
    }
  }

  private static Method projectionMethod() {
    try {
      Method method =
          OntologyArtifactReader.class.getDeclaredMethod(
              "reopenRefinedForProjection",
              ModulePublicationReference.class,
              ReopenedModulePublication.class);
      if (method.getReturnType() != OntologyRefinementInput.EffectiveCatalog.class) {
        throw new AssertionError(
            "reopenRefinedForProjection must return OntologyRefinementInput.EffectiveCatalog");
      }
      method.setAccessible(true);
      return method;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "RED: missing private OntologyArtifactReader.reopenRefinedForProjection(ModulePublicationReference, ReopenedModulePublication)",
          missing);
    }
  }

  private static OntologyRefinementInput.EffectiveCatalog invokeProjection(
      Method method,
      OntologyArtifactReader reader,
      ModulePublicationReference checkpoint,
      ReopenedModulePublication publication) {
    try {
      Object value = method.invoke(reader, checkpoint, publication);
      if (!(value instanceof OntologyRefinementInput.EffectiveCatalog catalog)) {
        throw new AssertionError("projection reader returned the wrong type");
      }
      return catalog;
    } catch (InvocationTargetException failure) {
      throw runtime(failure.getCause());
    } catch (IllegalAccessException failure) {
      throw new AssertionError("cannot invoke projection reader seam", failure);
    }
  }

  private static ReopenedModulePublication tamper(
      ReopenedModulePublication valid, Corruption corruption) {
    List<VerifiedCanonicalPayload> payloads = new ArrayList<>(valid.payloads());
    for (int index = 0; index < payloads.size(); index++) {
      VerifiedCanonicalPayload payload = payloads.get(index);
      if (corruption.fileName().equals(payload.descriptor().fileName())) {
        payloads.set(
            index,
            new VerifiedCanonicalPayload(payload.descriptor(), corruption.mutation().apply(payload)));
        return new ReopenedModulePublication(valid.reference(), valid.receipt(), payloads);
      }
    }
    throw new AssertionError("missing fixture payload: " + corruption.fileName());
  }

  private static ImmutableBytes mutateJsonl(
      VerifiedCanonicalPayload payload, Consumer<List<ObjectNode>> mutation) {
    List<ObjectNode> rows =
        new ArrayList<>(OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8()));
    mutation.accept(rows);
    return OntologyPublicationSupport.canonicalJsonl(rows);
  }

  private static ImmutableBytes mutateJson(
      VerifiedCanonicalPayload payload, Consumer<ObjectNode> mutation) {
    JsonNode parsed = CODEC.parseCanonical(payload.canonicalUtf8());
    if (!(parsed instanceof ObjectNode object)) {
      throw new AssertionError("fixture payload must be an object");
    }
    mutation.accept(object);
    return CODEC.encodeCanonical(object);
  }

  private static Published publishV3(Path root) throws Exception {
    Object base =
        invokeStatic(
            OntologyRefinementCanonicalStoreTest.class,
            "publishCanonicalBase",
            new Class<?>[] {Path.class},
            root);
    Object input = invokeNamed(OntologyRefinementCanonicalStoreTest.class, "refinementInput", base);
    ObjectNode inputWire =
        (ObjectNode) invokeNamed(OntologyRefinementCanonicalStoreTest.class, "inputWire", input);
    if (inputWire.withArray("sourceMaps").isEmpty()) {
      throw new AssertionError("real refinement fixture must provide at least one source map");
    }
    ObjectNode extraSourceMap = inputWire.withArray("sourceMaps").addObject();
    extraSourceMap.put("ref", "fixture-extra-source-map");
    extraSourceMap.set(
        "value", inputWire.withArray("sourceMaps").get(0).path("value").deepCopy());
    input = invokeNamed(OntologyRefinementCanonicalStoreTest.class, "reopenInput", inputWire);
    ObjectNode catalogWire =
        (ObjectNode)
            invokeNamed(
                OntologyRefinementCanonicalStoreTest.class,
                "effectiveCatalogWireWithAdditionalModelRaw",
                input);
    // The real EffectiveCatalog wire supports decision arrays; one structural entry makes its late log row testable.
    catalogWire.withArray("decisions").addObject();
    Object effectiveCatalog =
        invokeNamed(OntologyRefinementCanonicalStoreTest.class, "effectiveCatalog", catalogWire);

    Path storeRoot = (Path) invokeAccessor(base, "storeRoot");
    ModulePublicationReference checkpoint;
    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies =
          (CanonicalArtifactPolicyRegistry)
              invokeStatic(
                  OntologyRefinementCanonicalStoreTest.class,
                  "refinementPolicies",
                  new Class<?>[0]);
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      Object publication =
          invokeStatic(
              OntologyRefinementCanonicalStoreTest.class,
              "publishRefined",
              new Class<?>[] {
                CanonicalModuleArtifactStore.class,
                CanonicalAnalysisStepArtifactStore.class,
                CanonicalModuleArtifactStore.class,
                ArtifactControls.class,
                Object.class,
                Object.class
              },
              baseModules,
              steps,
              outputModules,
              controls,
              input,
              effectiveCatalog);
      if (!(publication instanceof OntologyPublication refined)) {
        throw new AssertionError("fixture publishRefined did not return OntologyPublication");
      }
      checkpoint = refined.checkpoint();
    }
    return new Published(storeRoot, checkpoint);
  }

  private static CanonicalArtifactPolicyRegistry refinementPolicies() throws Exception {
    return (CanonicalArtifactPolicyRegistry)
        invokeStatic(
            OntologyRefinementCanonicalStoreTest.class,
            "refinementPolicies",
            new Class<?>[0]);
  }

  private static Object invokeNamed(Class<?> owner, String name, Object argument) throws Exception {
    for (Method method : owner.getDeclaredMethods()) {
      if (method.getName().equals(name) && method.getParameterCount() == 1) {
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
    Method method = target.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, target);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("existing fixture helper failed", cause);
    }
  }

  private static RuntimeException runtime(Throwable failure) {
    if (failure instanceof RuntimeException runtime) return runtime;
    if (failure instanceof Error error) throw error;
    throw new AssertionError("projection reader seam failed", failure);
  }

  private record Published(Path storeRoot, ModulePublicationReference checkpoint) {
    private AnalysisRunId runId() {
      return ((AnalysisStepModuleAddress) checkpoint.address()).runId();
    }
  }

  @FunctionalInterface
  private interface PayloadMutation {
    ImmutableBytes apply(VerifiedCanonicalPayload payload);
  }

  private record Corruption(String name, String fileName, PayloadMutation mutation) {}
}
