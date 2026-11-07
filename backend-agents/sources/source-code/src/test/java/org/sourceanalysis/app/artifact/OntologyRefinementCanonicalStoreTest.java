package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedSupplement;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/**
 * T07 storage contract for the separately addressed refinement publication.
 *
 * <p>The production value type and reader seam are deliberately resolved reflectively while T07
 * is being introduced. A missing approved API therefore produces a useful contract failure rather
 * than preventing this test class from compiling.
 */
class OntologyRefinementCanonicalStoreTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final AnalysisRunId RUN =
      AnalysisRunId.parse("analysis-run:" + "1".repeat(64));
  private static final String INPUT_TYPE =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput";
  private static final String EFFECTIVE_CATALOG_TYPE = INPUT_TYPE + "$EffectiveCatalog";
  private static final String RAW_BYTES = "SYNTHETIC_PRIVATE_RAW_BYTES";
  private static final String NEW_MODEL_TASK_REF = "refinement-local-1";
  private static final String NEW_MODEL_DIAGNOSTIC = "NEW_MODEL_CAPTURE:object-document";
  private static final String NEW_MODEL_RAW_BYTES = "SYNTHETIC_NEW_MODEL_RAW";
  private static final String CHANGED_RAW_BYTES = "SYNTHETIC_CHANGED_PRIVATE_RAW_BYTES";
  private static final String AUD08_CANONICAL_MAP_MARKER = "AUD08_NEUTRAL_SOURCE_MAP_MARKER";
  private static final String AUD08_EXTRA_SOURCE_MAP_REF = "aud08-extra-source-map";
  private static final String REVIEWED_READING_TASK =
      "p09-same-basis-reviewed-relation-reading";
  private static final String REVIEWED_SOURCE_SCOPE = "p09-same-basis-reviewed-relation-scope";
  private static final String REVIEWED_SOURCE_KEY = "p09-reviewed-java-source";
  private static final String REVIEWED_SOURCE_REF = "p09-reviewed-java-unit";
  private static final String REVIEWED_BLOCK_REF = "p09-reviewed-java-block";
  private static final String REVIEWED_BASIS_REF = "p09-reviewed-java-quote";
  private static final String REVIEWED_RELATION_KEY = "p09-reviewed-relation-object-item";
  private static final String JAVA_QUOTE = "return mode.length();";
  private static final List<String> V3_FILES =
      List.of(
          "ontology-admission.json",
          "ontology-catalog.json",
          "ontology-coverage.json",
          "ontology-refinement.jsonl",
          "ontology-source-map.jsonl");

  @TempDir java.nio.file.Path temporaryDirectory;

  @Test
  void publishesV3FiveFileRefinementAndReopensSameGraphFacetsAndBothRawArtifacts()
      throws Exception {
    BasePublication base = publishCanonicalBase(temporaryDirectory.resolve("base"));
    Object input = refinementInput(base);
    ObjectNode inputBeforePublication = inputWire(input);
    ObjectNode catalogWire = effectiveCatalogWireWithAdditionalModelRaw(input);
    Object effectiveCatalog = effectiveCatalog(catalogWire);

    assertThat(catalogWire.path("rawArtifacts").size()).isEqualTo(2);
    assertRawArtifact(
        catalogWire, 0, base.localTaskRef(), "SYNTHETIC_PRIVATE_RAW_RETAINED", RAW_BYTES);
    assertRawArtifact(
        catalogWire, 1, NEW_MODEL_TASK_REF, NEW_MODEL_DIAGNOSTIC, NEW_MODEL_RAW_BYTES);

    ModulePublicationReference checkpoint;
    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      Object publication =
          publishRefined(
              baseModules, evidenceSteps, outputModules, controls, input, effectiveCatalog);
      assertThat(publication).isInstanceOf(OntologyPublication.class);
      checkpoint = ((OntologyPublication) publication).checkpoint();

      ReopenedModulePublication raw = outputModules.reopen(checkpoint);
      assertThat(raw.receipt().moduleVersion()).isEqualTo("v3");
      assertThat(raw.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyElementsOf(V3_FILES);
      assertThat(raw.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .doesNotContain("ontology-pair-results.jsonl");
      assertThat(raw.payloads())
          .extracting(payload -> payload.descriptor().artifactType())
          .containsExactly(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP");
      String refinementLog =
          new String(
              payload(raw, "ontology-refinement.jsonl")
                  .canonicalUtf8()
                  .copyToByteArray(),
              StandardCharsets.UTF_8);
      assertThat(refinementLog).contains(RAW_BYTES, NEW_MODEL_RAW_BYTES);
      assertThat(refinementLog)
          .contains(
              "\"taskRef\":\"" + base.localTaskRef() + "\"",
              "\"diagnostic\":\"SYNTHETIC_PRIVATE_RAW_RETAINED\"",
              "\"taskRef\":\"" + NEW_MODEL_TASK_REF + "\"",
              "\"diagnostic\":\"" + NEW_MODEL_DIAGNOSTIC + "\"");
    }

    // Reopen through a new handle and store instance to exercise the persisted artifact view.
    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, refinementPolicies());
      Object reopened =
          reopenRefined(outputModules, evidenceSteps, baseModules, checkpoint);
      ObjectNode reopenedWire = toJson(reopened);
      assertThat(inputWire(input)).isEqualTo(inputBeforePublication);
      ObjectNode inputWire = inputWire(input);
      assertThat(reopenedWire.path("sourceBasis")).isEqualTo(inputWire.path("sourceBasis"));
      assertThat(reopenedWire.path("baseCheckpoint")).isEqualTo(inputWire.path("baseCheckpoint"));
      assertThat(reopenedWire.at("/objects/0/key").asText()).isEqualTo("object-document");
      assertThat(reopenedWire.at("/objects/0/sourceFacets/0/facetId").asText())
          .isEqualTo("facet-document");
      assertThat(reopenedWire.at("/relations/0/key").asText())
          .isEqualTo("relation-document-item");
      assertThat(reopenedWire.path("rawArtifacts").size()).isEqualTo(2);
      assertRawArtifact(
          reopenedWire, 0, base.localTaskRef(), "SYNTHETIC_PRIVATE_RAW_RETAINED", RAW_BYTES);
      assertRawArtifact(
          reopenedWire, 1, NEW_MODEL_TASK_REF, NEW_MODEL_DIAGNOSTIC, NEW_MODEL_RAW_BYTES);
    }
  }

  @Test
  void publishesSameP09BasisReviewedRelationThroughV3AndReopensFreshly() throws Exception {
    BasePublication base =
        publishCanonicalBase(temporaryDirectory.resolve("same-p09-reviewed-relation"));
    Object input = refinementInput(base);
    ObjectNode inputWire = inputWire(input);
    ObjectNode baselineWire = effectiveCatalogWire(input);
    OntologyRefinementInput.EffectiveCatalog baseline =
        (OntologyRefinementInput.EffectiveCatalog) effectiveCatalog(baselineWire);

    P03NeutralSource p03Source = readP03NeutralSourceFixture();
    P09SourceMaterial p09Source = selectP09SourceMaterial(inputWire, p03Source);
    assertThat(p09Source.sourceKey())
        .isEqualTo(OntologyPublicationSupport.sourceKeyFor(base.sourceBasis()));
    VerifiedSourceTextSet trustedSource = syntheticTrustedSourceSet(base, p09Source);
    ObjectNode task = reviewedRelationTask(p09Source);
    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            p09Source.actualInput(),
            p09Source.sourceMap(),
            new OntologyRefinementInput.Task(task));
    ObjectNode reading = emptyBuildReading(prepared);
    ObjectNode decision = reviewedRelationDecision();
    ObjectNode supplement =
        reviewedRelationSupplement(base, baseline, trustedSource, reading, decision);

    OntologyReviewedSupplement verified =
        OntologyReviewedSupplement.verify(supplement, baseline, trustedSource);
    OntologyRefinementInput.EffectiveCatalog applied = verified.apply(baseline);
    ObjectNode appliedWire = applied.toJson();
    String reviewedRaw =
        new String(
            CODEC.encodeCanonical(reading.path("response")).copyToByteArray(),
            StandardCharsets.UTF_8);

    // Synthetic trusted-source fixture only: this is not a fresh reopen of a prepared source
    // archive. That future CLI/sourceReader check is outside this direct test.
    assertThat(p09Source.path()).isEqualTo(p03Source.path());
    assertThat(p09Source.text()).isEqualTo(p03Source.text());
    assertThat(p09Source.text()).contains(JAVA_QUOTE);
    assertThat(appliedWire.path("sourceBasis")).isEqualTo(inputWire.path("sourceBasis"));
    assertThat(appliedWire.path("baseCheckpoint"))
        .isEqualTo(inputWire.path("baseCheckpoint"));
    assertThat(appliedWire.path("relations")).anySatisfy(
        value -> assertThat(value.path("key").asText()).isEqualTo(REVIEWED_RELATION_KEY));
    assertThat(appliedWire.path("links").isMissingNode()).isTrue();
    assertThat(appliedWire.path("objects")).isEqualTo(baselineWire.path("objects"));
    assertThat(recordByKey(appliedWire, "relations", "relation-document-item"))
        .isEqualTo(recordByKey(baselineWire, "relations", "relation-document-item"));
    assertThat(decisionById(appliedWire, decision.path("decisionId").asText()))
        .isEqualTo(decision);
    JsonNode mapping = appliedWire.at("/projectionData/supplementRefinementMappings/0");
    assertThat(mapping.path("targetKind").asText()).isEqualTo("relations");
    assertThat(mapping.path("originalResponsePath").isNull()).isTrue();
    assertThat(appliedWire.path("rawArtifacts")).hasSize(2);
    assertThat(appliedWire.path("rawArtifacts")).anySatisfy(
        value -> assertThat(value.path("taskRef").asText()).isEqualTo(base.localTaskRef()));
    assertThat(appliedWire.path("rawArtifacts")).anySatisfy(
        value -> {
          assertThat(value.path("taskRef").asText()).isEqualTo(REVIEWED_READING_TASK);
          assertThat(value.path("rawBytes").asText()).isEqualTo(reviewedRaw);
        });

    ModulePublicationReference checkpoint;
    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      Object publication =
          publishRefined(
              baseModules, evidenceSteps, outputModules, controls, input, applied);
      checkpoint = ((OntologyPublication) publication).checkpoint();
      ReopenedModulePublication published = outputModules.reopen(checkpoint);
      assertThat(published.receipt().moduleVersion()).isEqualTo("v3");
      assertThat(published.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyElementsOf(V3_FILES);
    }

    // The second handle is intentionally opened after publication has closed its first handle.
    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, refinementPolicies());
      Object reopened = reopenRefined(outputModules, evidenceSteps, baseModules, checkpoint);
      ObjectNode reopenedWire = toJson(reopened);
      assertThat(reopenedWire.path("sourceBasis")).isEqualTo(inputWire.path("sourceBasis"));
      assertThat(reopenedWire.path("baseCheckpoint"))
          .isEqualTo(inputWire.path("baseCheckpoint"));
      assertThat(reopenedWire.path("objects")).isEqualTo(baselineWire.path("objects"));
      assertThat(recordByKey(reopenedWire, "relations", "relation-document-item"))
          .isEqualTo(recordByKey(baselineWire, "relations", "relation-document-item"));
      assertThat(recordByKey(reopenedWire, "relations", REVIEWED_RELATION_KEY))
          .isEqualTo(recordByKey(appliedWire, "relations", REVIEWED_RELATION_KEY));
      assertThat(reopenedWire.path("links").isMissingNode()).isTrue();
      assertThat(decisionById(reopenedWire, decision.path("decisionId").asText()))
          .isEqualTo(decision);
      JsonNode reopenedMapping =
          reopenedWire.at("/projectionData/supplementRefinementMappings/0");
      assertThat(reopenedMapping.path("targetKind").asText()).isEqualTo("relations");
      assertThat(reopenedMapping.path("originalResponsePath").isNull()).isTrue();
      assertThat(reopenedWire.at("/projectionData/supplementEvidenceIndex/0"))
          .isEqualTo(supplement.at("/verifiedSourceReceipts/0"));
      assertThat(reopenedWire.at("/projectionData/supplementDecisionLineage/0"))
          .isEqualTo(decision);
      assertThat(
              CODEC.encodeCanonical(reopenedWire.at("/projectionData/supplementReadings/0"))
                  .copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(reading).copyToByteArray());
      assertThat(reopenedWire.path("rawArtifacts")).hasSize(2);
      assertThat(reopenedWire.path("rawArtifacts")).anySatisfy(
          value -> assertThat(value.path("taskRef").asText()).isEqualTo(base.localTaskRef()));
      assertThat(reopenedWire.path("rawArtifacts")).anySatisfy(
          value -> {
            assertThat(value.path("taskRef").asText()).isEqualTo(REVIEWED_READING_TASK);
            assertThat(value.path("rawBytes").asText()).isEqualTo(reviewedRaw);
          });
    }
  }

  private static P03NeutralSource readP03NeutralSourceFixture() throws Exception {
    Class<?> fixtureType =
        Class.forName(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTaskPlannerTest");
    Method fixtureMethod = fixtureType.getDeclaredMethod("fixture");
    fixtureMethod.setAccessible(true);
    Object fixture = invokeFactory(fixtureMethod, null);
    Object materials = invokeDeclared(fixture, "materials");
    ObjectNode input = (ObjectNode) invokeDeclared(materials, "input");
    ObjectNode sourceMap = (ObjectNode) invokeDeclared(materials, "sourceMap");

    for (JsonNode body : input.path("bodyStore")) {
      if (!"JAVA".equals(body.path("language").asText())
          || !body.path("text").asText().contains(JAVA_QUOTE)) {
        continue;
      }
      String bodyRef = body.path("bodyRef").asText();
      JsonNode origin = rowByText(sourceMap.path("bodyOrigins"), "bodyRef", bodyRef);
      String path = originPath(origin);
      if (path == null) {
        throw new AssertionError("P03 neutral JAVA body has no source-origin path");
      }
      return new P03NeutralSource(body.path("text").asText(), path);
    }
    throw new AssertionError("P03 fixture has no neutral JAVA body containing " + JAVA_QUOTE);
  }

  private static P09SourceMaterial selectP09SourceMaterial(
      ObjectNode input, P03NeutralSource p03Source) {
    List<String> seenBodyRefs = new ArrayList<>();
    for (int pass = 0; pass < 2; pass++) {
      for (JsonNode entry : input.path("sourceMaps")) {
        String sourceMapRef = entry.path("ref").asText();
        boolean chosenLocalOutcome = isChosenLocalOutcomeMap(input, sourceMapRef);
        if ((pass == 0) != chosenLocalOutcome) {
          continue;
        }
        JsonNode sourceMapValue = entry.path("value");
        if (!(sourceMapValue instanceof ObjectNode sourceMap)) {
          continue;
        }
        for (JsonNode origin : sourceMap.path("bodyOrigins")) {
          String bodyRef = origin.path("bodyRef").asText();
          if (bodyRef.isBlank() || seenBodyRefs.contains(bodyRef)) {
            continue;
          }
          seenBodyRefs.add(bodyRef);
          JsonNode range = origin.path("range");
          if (!range.isObject()) {
            continue;
          }
          String text = range.path("text").asText();
          String path = originPath(origin);
          String computedSha256 = sha256(text.getBytes(StandardCharsets.UTF_8));
          String storedSha256 = originSha256(origin);
          if (!p03Source.text().equals(text)
              || !p03Source.path().equals(path)
              || (storedSha256 != null && !storedSha256.equals(computedSha256))
              || range.path("startOffsetUtf16").asInt(-1) != 0
              || range.path("lengthUtf16").asInt(-1) != text.length()
              || !hasMatchingSourceLocator(sourceMap, origin, path, text)) {
            continue;
          }
          ObjectNode selectedMap = sourceMap.deepCopy();
          String sourceKey = selectedMap.path("sourceKey").asText();
          if (sourceKey.isBlank()) {
            throw new AssertionError("P09 selected source map has no source key");
          }
          return new P09SourceMaterial(
              bodyRef,
              text,
              path,
              computedSha256,
              sourceKey,
              reviewedSourceMap(selectedMap, bodyRef, text, path, computedSha256),
              reviewedActualInput(bodyRef, text));
        }
      }
    }
    throw new AssertionError(
        "P09 input sourceMaps has no body origin/range matching the P03 neutral JAVA body and path");
  }

  private static boolean isChosenLocalOutcomeMap(ObjectNode input, String sourceMapRef) {
    if (!sourceMapRef.startsWith("canonical-outcome:")) {
      return false;
    }
    for (JsonNode record : input.path("records")) {
      if (!"LOCAL".equals(record.path("kind").asText())) {
        continue;
      }
      for (JsonNode ref : record.path("sourceMapRefs")) {
        if (sourceMapRef.equals(ref.asText())) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean hasMatchingSourceLocator(
      ObjectNode sourceMap, JsonNode origin, String path, String text) {
    String originalIdentity = origin.path("originalIdentity").asText();
    if (originalIdentity.isBlank()) {
      return false;
    }
    for (JsonNode locator : sourceMap.path("sourceLocators")) {
      JsonNode range = locator.path("range");
      if (!originalIdentity.equals(locator.path("originalIdentity").asText())
          || !path.equals(originPath(locator))
          || !range.isObject()
          || range.path("startOffsetUtf16").asInt(-1) != 0
          || range.path("lengthUtf16").asInt(-1) != text.length()
          || !text.equals(range.path("text").asText())) {
        continue;
      }
      return true;
    }
    return false;
  }

  private static VerifiedSourceTextSet syntheticTrustedSourceSet(
      BasePublication base, P09SourceMaterial source) {
    byte[] bytes = source.text().getBytes(StandardCharsets.UTF_8);
    String digest = sha256(bytes);
    if (!digest.equals(source.sha256())) {
      throw new AssertionError("P09 source body digest is not its UTF-8 digest");
    }
    ArtifactControls controls =
        OntologyP09StorageFixture.controls(OntologyP09StorageFixture.policies());
    return new VerifiedSourceTextSet(
        base.sourceBasis().snapshotId().value(),
        "BOUNDED_PATH_SET",
        false,
        syntheticReference("synthetic-capability-profile", 'a'),
        syntheticReference("synthetic-source-inventory", 'b'),
        syntheticReference("synthetic-verified-snapshot", 'c'),
        controls,
        List.of(
            new VerifiedSourceTextDocument(
                ArtifactId.parse(
                    "file:" + sha256((source.path() + digest).getBytes(StandardCharsets.UTF_8))),
                source.path(),
                "100644",
                "text/x-java",
                bytes.length,
                new Sha256Digest(digest),
                ImmutableBytes.copyOf(bytes))));
  }

  private static ObjectNode reviewedRelationTask(P09SourceMaterial source) {
    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", REVIEWED_READING_TASK)
        .put("kind", "BUILD")
        .put("question", "核对冻结 Java 源码中的关系标记。");
    task.putArray("scopeTaskRefs").add(REVIEWED_SOURCE_SCOPE);
    task.putArray("candidateMenu");
    task.putArray("sourceMenu")
        .addObject()
        .put("shortKey", REVIEWED_SOURCE_KEY)
        .put("sourceTaskRef", REVIEWED_SOURCE_SCOPE)
        .put("sourceKey", source.sourceKey())
        .put("sourceRef", REVIEWED_SOURCE_REF)
        .put("blockRef", REVIEWED_BLOCK_REF);
    task.putArray("recordKinds").add("links");
    task.putObject("modelConfiguration")
        .put("model", "gpt-5.6-luna")
        .put("reasoningEffort", "xhigh")
        .put("serviceTier", "default")
        .put("fastMode", false);

    return task;
  }

  private static ObjectNode reviewedSourceMap(
      ObjectNode selectedMap, String bodyRef, String text, String path, String sha256) {
    selectedMap.putArray("readingBlocks")
        .addObject()
        .put("sourceRef", REVIEWED_SOURCE_REF)
        .put("blockRef", REVIEWED_BLOCK_REF)
        .put("bodyRef", bodyRef)
        .put("originalBodyRef", bodyRef)
        .putObject("sourceRange")
        .put("bodyRef", bodyRef)
        .put("projectedStartOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("sourceStartOffsetUtf16", 0)
        .put("path", path)
        .put("sha256", sha256);
    selectedMap.withArray("sourceLocators")
        .addObject()
        .put("unitRef", REVIEWED_SOURCE_REF)
        .put("path", path)
        .put("sha256", sha256)
        .putObject("range")
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("text", text);
    return selectedMap;
  }

  private static ObjectNode reviewedActualInput(String bodyRef, String text) {
    ObjectNode input = JSON.createObjectNode();
    input.putArray("bodyStore")
        .addObject()
        .put("bodyRef", bodyRef)
        .put("language", "JAVA")
        .put("text", text);
    ObjectNode unit = input.putArray("sourceUnits").addObject();
    unit.put("unitRef", REVIEWED_SOURCE_REF).put("role", "BACKEND_IMPLEMENTATION");
    unit.putArray("useRefs").add("p09-reviewed-source-use");
    unit.putArray("selectionRefs").add("p09-reviewed-source-selection");
    unit.putArray("blocks")
        .addObject()
        .put("blockRef", REVIEWED_BLOCK_REF)
        .put("bodyRef", bodyRef);
    return input;
  }

  private static ObjectNode emptyBuildReading(OntologyRefinementInput.PreparedRead prepared) {
    ObjectNode response =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-refinement-response-v1")
            .put("taskKey", REVIEWED_READING_TASK);
    response.putArray("explicitDecisions");
    response.putArray("readRequests");
    response.putArray("issues");
    response.putArray("links");
    byte[] raw = CODEC.encodeCanonical(response).copyToByteArray();

    ObjectNode reading = JSON.createObjectNode();
    reading.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    reading.put("taskKey", REVIEWED_READING_TASK);
    reading.put("kind", prepared.request().taskKind());
    reading.set("request", requestReceipt(prepared.request()));
    reading.putObject("rawResponse")
        .put("status", "COMPLETE")
        .put("actualBytes", raw.length)
        .put("retentionLimitBytes", StructuredModelRawCapture.RETENTION_LIMIT_BYTES);
    reading.set("response", response);
    reading.putArray("diagnostics");
    reading.putObject("metadata").set("sourceMap", prepared.sourceMap());
    return reading;
  }

  private static ObjectNode reviewedRelationDecision() {
    ObjectNode after =
        JSON.createObjectNode()
            .put("key", REVIEWED_RELATION_KEY)
            .put("name", "P09 同基准审定关系")
            .put("kind", "LINK")
            .put("from", "object-document")
            .put("to", "object-item")
            .put("meaning", "由同一 P09 基准中的冻结源码连续片段审定");
    ObjectNode facet = after.putArray("sourceFacets").addObject();
    facet
        .put("facetId", "facet-" + REVIEWED_RELATION_KEY)
        .put("sourceRecordRef", "p09-reviewed-source-record:" + REVIEWED_RELATION_KEY)
        .put("sourceReviewState", "SOURCE_REVIEWED")
        .put("sourceReviewed", true)
        .put("sourceKey", REVIEWED_SOURCE_KEY)
        .put("quote", JAVA_QUOTE);
    facet.putObject("definition")
        .put("name", "P09 同基准审定关系")
        .put("meaning", "冻结源码中的关系标记");
    facet.putArray("facts").add("冻结源码连续片段包含关系标记");
    facet.putArray("conditions");
    facet.putArray("basisRefs").add(REVIEWED_BASIS_REF);
    after.putArray("support")
        .addObject()
        .put("sourceKey", REVIEWED_SOURCE_KEY)
        .put("quote", JAVA_QUOTE);

    ObjectNode decision =
        JSON.createObjectNode()
            .put("decisionId", "p09-reviewed-relation-add")
            .put("kind", "ADD_RECORD")
            .put("targetKind", "links")
            .put("targetKey", REVIEWED_RELATION_KEY)
            .put("readingTaskKey", REVIEWED_READING_TASK)
            .putNull("before")
            .putNull("reviewBefore")
            .putNull("readingRecordPath")
            .set("after", after);
    decision.putArray("basisRefs").add(REVIEWED_BASIS_REF);
    decision.putArray("reasons").add("同一 P09 基准的冻结源码连续片段经来源审定后新增关系");
    return decision;
  }

  private static ObjectNode reviewedRelationSupplement(
      BasePublication base,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source,
      ObjectNode reading,
      ObjectNode decision) {
    String baselineSha256 = canonicalSha256(baseline.toJson());
    String sourceBasisKey = OntologyPublicationSupport.sourceKeyFor(base.sourceBasis());
    if (source.documents().size() != 1) {
      throw new AssertionError(
          "P09 reviewed source fixture must contain exactly one source document");
    }
    VerifiedSourceTextDocument sourceDocument = source.documents().get(0);
    String sourceText =
        new String(sourceDocument.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    int quoteStart = sourceText.indexOf(JAVA_QUOTE);
    if (quoteStart < 0) {
      throw new AssertionError("P09 reviewed source fixture has no exact JAVA quote");
    }
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", OntologyReviewedSupplement.VERSION);
    wire.put("baselineSha256", baselineSha256);
    wire.put("sourceBasisKey", sourceBasisKey);
    wire.putArray("readings").add(reading);
    wire.putArray("rawCaptures").add(rawCapture(reading));
    wire.putArray("verifiedSourceReceipts")
        .addObject()
        .put("basisRef", REVIEWED_BASIS_REF)
        .put("sourceRef", sourceDocument.path() + "#" + quoteStart)
        .put("quote", JAVA_QUOTE)
        .put("path", sourceDocument.path())
        .put("sha256", sourceDocument.sha256().value())
        .put("startOffsetUtf16", quoteStart)
        .put("lengthUtf16", JAVA_QUOTE.length())
        .put("verification", "CONTINUOUS_RAW_MATCH")
        .put("sourceBasisKey", sourceBasisKey);
    wire.putArray("decisions").add(decision);
    wire.putArray("businessScopes")
        .addObject()
        .put("key", "p09-reviewed-relation-scope")
        .put("name", "P09 同基准源码审定范围")
        .putArray("objectRefs")
        .add("object-document")
        .add("object-item");
    wire.putArray("relationBindings");
    wire.putObject("receipt")
        .put("schemaVersion", "ontology-reviewed-supplement-receipt-v1")
        .put("baselineSha256", baselineSha256)
        .put("sourceBasisKey", sourceBasisKey)
        .put("reviewState", "AGENT_REVIEWED")
        .put("decisionCount", 1);
    return wire;
  }

  private static ObjectNode rawCapture(ObjectNode reading) {
    byte[] raw = CODEC.encodeCanonical(reading.path("response")).copyToByteArray();
    ObjectNode capture =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-raw-capture-v1")
            .put("status", "COMPLETE")
            .put("actualBytes", raw.length)
            .put("retentionLimitBytes", StructuredModelRawCapture.RETENTION_LIMIT_BYTES)
            .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(raw));
    return JSON.createObjectNode().put("taskKey", REVIEWED_READING_TASK).set("capture", capture);
  }

  private static ObjectNode requestReceipt(StructuredModelRequest request) {
    return JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-request-v1")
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
  }

  private static ArtifactReference syntheticReference(String prefix, char fill) {
    return new ArtifactReference(
        ArtifactId.parse(prefix + ":" + String.valueOf(fill).repeat(64)),
        new Sha256Digest(String.valueOf((char) (fill + 1)).repeat(64)));
  }

  private static JsonNode recordByKey(ObjectNode catalog, String category, String key) {
    for (JsonNode value : catalog.path(category)) {
      if (key.equals(value.path("key").asText())) {
        return value;
      }
    }
    throw new AssertionError("missing " + category + " record: " + key);
  }

  private static JsonNode decisionById(ObjectNode catalog, String decisionId) {
    for (JsonNode value : catalog.path("decisions")) {
      if (decisionId.equals(value.path("decisionId").asText())) {
        return value;
      }
    }
    throw new AssertionError("missing reviewed decision: " + decisionId);
  }

  private static JsonNode rowByText(JsonNode rows, String field, String value) {
    for (JsonNode row : rows) {
      if (value.equals(row.path(field).asText())) {
        return row;
      }
    }
    return null;
  }

  private static String originPath(JsonNode origin) {
    if (origin == null || !origin.isObject()) {
      return null;
    }
    String path = origin.path("path").asText();
    if (!path.isBlank()) {
      return path;
    }
    path = origin.path("range").path("path").asText();
    return path.isBlank() ? null : path;
  }

  private static String originSha256(JsonNode origin) {
    if (origin == null || !origin.isObject()) {
      return null;
    }
    String sha256 = origin.path("sha256").asText();
    if (!sha256.isBlank()) {
      return sha256;
    }
    sha256 = origin.path("range").path("sha256").asText();
    return sha256.isBlank() ? null : sha256;
  }

  private static Object invokeDeclared(Object target, String methodName) throws Exception {
    Method method = target.getClass().getDeclaredMethod(methodName);
    method.setAccessible(true);
    return invokeFactory(method, target);
  }

  private static String sha256(byte[] bytes) {
    return OntologyPublicationSupport.sha256Hex(bytes);
  }

  private static String canonicalSha256(JsonNode value) {
    return sha256(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static ObjectNode canonicalOutcomeSourceMapWithBodyRange(ObjectNode input) {
    List<String> diagnostics = new ArrayList<>();
    for (JsonNode entry : input.path("sourceMaps")) {
      String ref = entry.path("ref").asText();
      JsonNode value = entry.path("value");
      if (!ref.startsWith("canonical-outcome:")) {
        continue;
      }
      if (!value.isObject()) {
        if (diagnostics.size() < 8) {
          diagnostics.add("ref=" + ref + ",value=" + value.getNodeType());
        }
        continue;
      }
      JsonNode bodyOrigins = value.path("bodyOrigins");
      if (!bodyOrigins.isArray() || bodyOrigins.isEmpty()) {
        if (diagnostics.size() < 8) {
          diagnostics.add(
              "ref="
                  + ref
                  + ",key="
                  + value.path("sourceKey").asText()
                  + ",bodyOrigins="
                  + bodyOrigins.getNodeType());
        }
        continue;
      }
      for (int originIndex = 0; originIndex < bodyOrigins.size(); originIndex++) {
        JsonNode origin = bodyOrigins.path(originIndex);
        JsonNode range = origin.path("range");
        if (origin.path("bodyRef").isTextual()
            && range.isObject()
            && range.path("text").isTextual()
            && !range.path("text").asText().isBlank()) {
          return (ObjectNode) value;
        }
        if (diagnostics.size() < 8) {
          diagnostics.add(
              "ref="
                  + ref
                  + ",key="
                  + value.path("sourceKey").asText()
                  + ",origin="
                  + originIndex
                  + ",bodyRef="
                  + origin.path("bodyRef").asText()
                  + ",path="
                  + originPath(origin)
                  + ",rangeStart="
                  + range.path("startOffsetUtf16").asInt(-1)
                  + ",rangeLength="
                  + range.path("lengthUtf16").asInt(-1)
                  + ",textLength="
                  + (range.path("text").isTextual() ? range.path("text").asText().length() : -1));
        }
      }
    }
    throw new AssertionError(
        "real P09 refinement input has no canonical-outcome source map with a body range"
            + (diagnostics.isEmpty() ? "" : "; " + String.join("; ", diagnostics)));
  }

  @Test
  void rejectsCanonicalOutcomeSourceMapValueDriftAgainstFreshP09BaseBeforeInstallingV3()
      throws Exception {
    BasePublication base =
        publishCanonicalBase(temporaryDirectory.resolve("canonical-outcome-source-map-drift"));
    OntologyRefinementInput originalInput =
        (OntologyRefinementInput) refinementInput(base);
    ObjectNode driftedWire = inputWire(originalInput);
    ObjectNode driftedSourceMap = canonicalOutcomeSourceMapWithBodyRange(driftedWire);
    driftedSourceMap.put("aud08Marker", AUD08_CANONICAL_MAP_MARKER);
    OntologyRefinementInput driftedInput =
        (OntologyRefinementInput) reopenInput(driftedWire);
    Object effectiveCatalog = effectiveCatalog(effectiveCatalogWire(originalInput));

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      InstallObservingStore outputModules =
          new InstallObservingStore(
              OntologyP09StorageFixture.moduleStore(handle, outputPolicies));

      assertThatThrownBy(
              () ->
                  publishRefinedUnchecked(
                      baseModules,
                      evidenceSteps,
                      outputModules,
                      controls,
                      driftedInput,
                      effectiveCatalog))
          .as("fresh Publisher must compare canonical source-map values with the reopened P09 base")
          .isInstanceOf(RuntimeException.class);
      assertThat(outputModules.installCount())
          .as("canonical source-map drift must be rejected before v3 installation")
          .isZero();
    }
  }

  @Test
  void rejectsCanonicalOutcomeSourceMapValueDriftWithVerifiedBaseBeforeInstallingV3()
      throws Exception {
    BasePublication base =
        publishCanonicalBase(temporaryDirectory.resolve("verified-canonical-outcome-source-map-drift"));
    OntologyRefinementInput originalInput =
        (OntologyRefinementInput) refinementInput(base);
    ObjectNode driftedWire = inputWire(originalInput);
    ObjectNode driftedSourceMap = canonicalOutcomeSourceMapWithBodyRange(driftedWire);
    driftedSourceMap.put("aud08Marker", AUD08_CANONICAL_MAP_MARKER);
    OntologyRefinementInput driftedInput =
        (OntologyRefinementInput) reopenInput(driftedWire);
    OntologyRefinementInput.EffectiveCatalog effectiveCatalog =
        (OntologyRefinementInput.EffectiveCatalog)
            effectiveCatalog(effectiveCatalogWire(originalInput));

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      OntologyArtifactReader.OpenedRefinementBase opened =
          new OntologyArtifactReader(baseModules, evidenceSteps)
              .openRefinementBase(
                  base.catalogCheckpoint(),
                  base.sourceBasis(),
                  driftedInput.scope(),
                  driftedInput.budget());
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      InstallObservingStore outputModules =
          new InstallObservingStore(
              OntologyP09StorageFixture.moduleStore(handle, outputPolicies));

      assertThatThrownBy(
              () ->
                  new OntologyCatalogPublisher(
                          baseModules, evidenceSteps, outputModules, controls)
                      .publishRefined(
                          RUN,
                          controls,
                          driftedInput,
                          effectiveCatalog,
                          opened.binding()))
          .as("verified-binding Publisher must use the same canonical source-map comparison")
          .isInstanceOf(RuntimeException.class);
      assertThat(outputModules.installCount())
          .as("verified canonical source-map drift must be rejected before v3 installation")
          .isZero();
    }
  }

  @Test
  void preservesCanonicalSourceMapsAndExplicitExtraThroughPublisherAndFreshReader()
      throws Exception {
    BasePublication base =
        publishCanonicalBase(temporaryDirectory.resolve("canonical-source-map-extra"));
    OntologyRefinementInput originalInput =
        (OntologyRefinementInput) refinementInput(base);
    ObjectNode extendedWire = inputWire(originalInput);
    ObjectNode actualOutcomeSourceMap = canonicalOutcomeSourceMapWithBodyRange(extendedWire);
    ObjectNode extra = extendedWire.withArray("sourceMaps").addObject();
    extra.put("ref", AUD08_EXTRA_SOURCE_MAP_REF);
    extra.set("value", actualOutcomeSourceMap.deepCopy());
    OntologyRefinementInput extendedInput =
        (OntologyRefinementInput) reopenInput(extendedWire);
    OntologyRefinementInput.EffectiveCatalog effectiveCatalog =
        (OntologyRefinementInput.EffectiveCatalog)
            effectiveCatalog(effectiveCatalogWire(extendedInput));
    ObjectNode expectedCatalog = effectiveCatalog.toJson();
    expectedCatalog.set("scope", extendedWire.path("scope").deepCopy());
    List<String> expectedSourceMapRefs = new ArrayList<>();
    for (JsonNode entry : extendedWire.path("sourceMaps")) {
      expectedSourceMapRefs.add(entry.path("ref").asText());
    }

    ModulePublicationReference checkpoint;
    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      OntologyPublication publication =
          (OntologyPublication)
              publishRefined(
                  baseModules,
                  evidenceSteps,
                  outputModules,
                  controls,
                  extendedInput,
                  effectiveCatalog);
      checkpoint = publication.checkpoint();
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, refinementPolicies());
      OntologyArtifactReader reader =
          new OntologyArtifactReader(outputModules, evidenceSteps, baseModules);
      ObjectNode reopenedWire = reader.reopenRefined(checkpoint).toJson();

      assertThat(CODEC.encodeCanonical(reopenedWire).copyToByteArray())
          .as("fresh Reader must preserve the original raw and business catalog JSON")
          .isEqualTo(CODEC.encodeCanonical(expectedCatalog).copyToByteArray());
      assertThat(reopenedWire.path("rawArtifacts")).anySatisfy(
          value -> assertThat(value.path("rawBytes").asText()).isEqualTo(RAW_BYTES));
      assertThat(CODEC.encodeCanonical(reopenedWire.path("objects")).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(expectedCatalog.path("objects")).copyToByteArray());

      ReopenedModulePublication published = outputModules.reopen(checkpoint);
      List<ObjectNode> sourceMapRows =
          OntologyPublicationSupport.parseCanonicalJsonl(
              payload(published, "ontology-source-map.jsonl").canonicalUtf8());
      assertThat(sourceMapRows)
          .filteredOn(row -> "SOURCE_MAP".equals(row.path("recordKind").asText()))
          .extracting(row -> row.path("ref").asText())
          .containsExactlyInAnyOrderElementsOf(expectedSourceMapRefs);
      ObjectNode extraRow =
          sourceMapRows.stream()
              .filter(row -> AUD08_EXTRA_SOURCE_MAP_REF.equals(row.path("ref").asText()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing AUD08 extra source-map row"));
      assertThat(CODEC.encodeCanonical(extraRow.path("value")).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(actualOutcomeSourceMap).copyToByteArray());
      assertThat(extraRow.path("valueSha256").asText())
          .isEqualTo(canonicalSha256(actualOutcomeSourceMap));
    }
  }

  @Test
  void rejectsSelfConsistentCanonicalSourceMapDriftOnIndependentFreshV3Read()
      throws Exception {
    BasePublication base =
        publishCanonicalBase(
            temporaryDirectory.resolve("fresh-reader-canonical-source-map-drift"));
    Object input = refinementInput(base);
    Object effectiveCatalog = effectiveCatalog(effectiveCatalogWire(input));
    ObjectNode expectedCatalog = toJson(effectiveCatalog);
    expectedCatalog.set("scope", inputWire(input).path("scope").deepCopy());
    ModulePublicationReference originalCheckpoint;

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);

      OntologyPublication published =
          (OntologyPublication)
              publishRefined(
                  baseModules, evidenceSteps, outputModules, controls, input, effectiveCatalog);
      originalCheckpoint = published.checkpoint();
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      OntologyArtifactReader reader =
          new OntologyArtifactReader(outputModules, evidenceSteps, baseModules);

      ReopenedModulePublication original = outputModules.reopen(originalCheckpoint);
      ObjectNode originalCatalog = reader.reopenRefined(originalCheckpoint).toJson();
      assertThat(CODEC.encodeCanonical(originalCatalog).copyToByteArray())
          .as("the original valid v3 publication must still reopen with business and raw data")
          .isEqualTo(CODEC.encodeCanonical(expectedCatalog).copyToByteArray());

      List<ObjectNode> originalSourceMapRows =
          OntologyPublicationSupport.parseCanonicalJsonl(
              payload(original, OntologyCatalogPublisher.SOURCE_MAP_FILE).canonicalUtf8());
      ObjectNode originalTargetRow =
          originalSourceMapRows.stream()
              .filter(row -> "SOURCE_MAP".equals(row.path("recordKind").asText()))
              .filter(row -> row.path("ref").asText().startsWith("canonical-outcome:"))
              .findFirst()
              .orElseThrow(
                  () -> new AssertionError("missing real canonical-outcome source-map row"));
      String targetRef = originalTargetRow.path("ref").asText();
      ObjectNode originalTargetValue =
          ((ObjectNode) originalTargetRow.path("value")).deepCopy();

      List<ObjectNode> modifiedSourceMapRows = new ArrayList<>();
      ObjectNode modifiedTargetValue = null;
      for (ObjectNode row : originalSourceMapRows) {
        ObjectNode copy = row.deepCopy();
        if (targetRef.equals(copy.path("ref").asText())) {
          modifiedTargetValue = ((ObjectNode) copy.path("value")).deepCopy();
          modifiedTargetValue.put("aud08Marker", AUD08_CANONICAL_MAP_MARKER);
          copy.set("value", modifiedTargetValue);
          copy.put("valueSha256", canonicalSha256(modifiedTargetValue));
        }
        modifiedSourceMapRows.add(copy);
      }
      assertThat(modifiedTargetValue).isNotNull();
      assertThat(modifiedSourceMapRows).hasSize(originalSourceMapRows.size());
      for (int index = 0; index < originalSourceMapRows.size(); index++) {
        if (targetRef.equals(originalSourceMapRows.get(index).path("ref").asText())) {
          continue;
        }
        assertThat(CODEC.encodeCanonical(modifiedSourceMapRows.get(index)).copyToByteArray())
            .as("only the selected canonical-outcome source-map row may change")
            .isEqualTo(
                CODEC.encodeCanonical(originalSourceMapRows.get(index)).copyToByteArray());
      }
      assertThat(CODEC.encodeCanonical(modifiedTargetValue).copyToByteArray())
          .as("the changed row must differ from the actual v2 canonical value")
          .isNotEqualTo(CODEC.encodeCanonical(originalTargetValue).copyToByteArray());

      CanonicalModulePayload modifiedSourceMapPayload =
          OntologyPublicationSupport.jsonlPayload(
              outputModules,
              OntologyCatalogPublisher.SOURCE_MAP_FILE,
              OntologyCatalogPublisher.SOURCE_MAP_TYPE,
              OntologyCatalogPublisher.REFINEMENT_SOURCE_MAP_SCHEMA,
              modifiedSourceMapRows);
      List<CanonicalModulePayload> modifiedPayloads = new ArrayList<>();
      for (VerifiedCanonicalPayload verified : original.payloads()) {
        if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(verified.descriptor().fileName())) {
          modifiedPayloads.add(modifiedSourceMapPayload);
          continue;
        }
        ArtifactDescriptor descriptor = verified.descriptor();
        modifiedPayloads.add(
            new CanonicalModulePayload(
                descriptor.fileName(),
                descriptor.artifactType(),
                descriptor.schemaVersion(),
                descriptor.artifactId(),
                descriptor.mediaType(),
                verified.canonicalUtf8()));
      }

      ModuleReceipt originalReceipt = original.receipt();
      AnalysisStepModuleAddress modifiedAddress =
          new AnalysisStepModuleAddress(
              AnalysisRunId.parse("analysis-run:" + "2".repeat(64)),
              AnalysisStepKey.REPOSITORY_KNOWLEDGE,
              6,
              "ontology-catalog-publisher");
      InstalledModulePublication installed =
          outputModules.install(
              new ModuleInstallRequest(
                  modifiedAddress,
                  originalReceipt.moduleVersion(),
                  originalReceipt.upstreamArtifacts(),
                  originalReceipt.controls(),
                  originalReceipt.status(),
                  originalReceipt.gapRefs(),
                  modifiedPayloads));
      ModulePublicationReference modifiedCheckpoint = installed.reference();

      ReopenedModulePublication modified = outputModules.reopen(modifiedCheckpoint);
      assertThat(modified.reference()).isEqualTo(modifiedCheckpoint);
      assertThat(modifiedCheckpoint.address()).isEqualTo(modifiedAddress);
      assertThat(modifiedCheckpoint).isNotEqualTo(originalCheckpoint);
      assertThat(modified.receipt().moduleVersion()).isEqualTo(originalReceipt.moduleVersion());
      assertThat(modified.receipt().upstreamArtifacts())
          .isEqualTo(originalReceipt.upstreamArtifacts());
      assertThat(modified.receipt().controls()).isEqualTo(originalReceipt.controls());
      assertThat(modified.receipt().status()).isEqualTo(originalReceipt.status());
      assertThat(modified.receipt().gapRefs()).isEqualTo(originalReceipt.gapRefs());

      VerifiedCanonicalPayload reopenedModifiedSourceMap =
          payload(modified, OntologyCatalogPublisher.SOURCE_MAP_FILE);
      assertThat(reopenedModifiedSourceMap.canonicalUtf8().copyToByteArray())
          .isEqualTo(modifiedSourceMapPayload.canonicalUtf8().copyToByteArray());
      assertThat(reopenedModifiedSourceMap.descriptor().sha256().value())
          .isEqualTo(sha256(modifiedSourceMapPayload.canonicalUtf8().copyToByteArray()));
      List<ObjectNode> reopenedModifiedRows =
          OntologyPublicationSupport.parseCanonicalJsonl(
              reopenedModifiedSourceMap.canonicalUtf8());
      ObjectNode reopenedModifiedTargetRow =
          reopenedModifiedRows.stream()
              .filter(row -> targetRef.equals(row.path("ref").asText()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing modified canonical source-map row"));
      assertThat(reopenedModifiedTargetRow.path("valueSha256").asText())
          .isEqualTo(canonicalSha256(modifiedTargetValue));
      assertThat(CODEC.encodeCanonical(reopenedModifiedTargetRow.path("value")).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(modifiedTargetValue).copyToByteArray());

      ReopenedModulePublication reopenedOriginal = outputModules.reopen(originalCheckpoint);
      ObjectNode reopenedOriginalCatalog = reader.reopenRefined(originalCheckpoint).toJson();
      assertThat(CODEC.encodeCanonical(reopenedOriginalCatalog).copyToByteArray())
          .as("installing the drifted publication must not alter the old business/raw publication")
          .isEqualTo(CODEC.encodeCanonical(originalCatalog).copyToByteArray());
      ObjectNode reopenedOriginalTargetRow =
          OntologyPublicationSupport.parseCanonicalJsonl(
                  payload(reopenedOriginal, OntologyCatalogPublisher.SOURCE_MAP_FILE).canonicalUtf8())
              .stream()
              .filter(row -> targetRef.equals(row.path("ref").asText()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing original canonical source-map row"));
      assertThat(CODEC.encodeCanonical(reopenedOriginalTargetRow.path("value")).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(originalTargetValue).copyToByteArray());

      assertThatThrownBy(() -> reader.reopenRefined(modifiedCheckpoint))
          .as("fresh Reader must reject a self-consistent source-map value drift")
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Test
  void rejectsWrongProducerReferenceBeforeRefinedReaderCanReopen() throws Exception {
    BasePublication base = publishCanonicalBase(temporaryDirectory.resolve("wrong-producer"));
    Object input = refinementInput(base);
    Object effectiveCatalog = effectiveCatalog(effectiveCatalogWire(input));
    ModulePublicationReference checkpoint;
    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      Object publication =
          publishRefined(
              baseModules, evidenceSteps, outputModules, controls, input, effectiveCatalog);
      checkpoint = ((OntologyPublication) publication).checkpoint();
    }
    ModulePublicationReference wrongProducer =
        new ModulePublicationReference(
            new AnalysisStepModuleAddress(
                RUN,
                AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                1,
                "business-process-publisher"),
            checkpoint.moduleArtifactRoot(),
            checkpoint.moduleReceiptId(),
            checkpoint.moduleReceiptSha256());

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, OntologyP09StorageFixture.policies());
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies());
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, refinementPolicies());
      assertThatThrownBy(
              () ->
                  reopenRefinedUnchecked(
                      outputModules, evidenceSteps, baseModules, wrongProducer))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Test
  void rejectsRefinedPublicationWhenInputSourceBasisDrifts() throws Exception {
    BasePublication base = publishCanonicalBase(temporaryDirectory.resolve("source-drift"));
    Object input = refinementInput(base);
    ObjectNode driftedWire = inputWire(input);
    String driftedSnapshot = "snapshot:" + "3".repeat(64);
    driftedWire.with("sourceBasis").with("snapshotId").put("value", driftedSnapshot);
    driftedWire
        .with("sourceBasis")
        .with("preparedSource")
        .with("sourceVersionId")
        .put("value", driftedSnapshot);
    Object driftedInput = reopenInput(driftedWire);
    Object effectiveCatalog = effectiveCatalog(effectiveCatalogWire(input));

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);

      assertThatThrownBy(
              () ->
                  publishRefinedUnchecked(
                      baseModules,
                      evidenceSteps,
                      outputModules,
                      controls,
                      driftedInput,
                      effectiveCatalog))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Test
  void rejectsChangedRawBytesForExistingInputArtifactIdentity() throws Exception {
    BasePublication base = publishCanonicalBase(temporaryDirectory.resolve("raw-replacement"));
    Object input = refinementInput(base);
    ObjectNode catalogWire = effectiveCatalogWire(input);
    ObjectNode existingRaw = (ObjectNode) catalogWire.withArray("rawArtifacts").get(0);
    existingRaw.put("rawBytes", CHANGED_RAW_BYTES);
    Object effectiveCatalog = effectiveCatalog(catalogWire);

    assertThat(existingRaw.path("taskRef").asText()).isEqualTo(base.localTaskRef());
    assertThat(existingRaw.path("diagnostic").asText())
        .isEqualTo("SYNTHETIC_PRIVATE_RAW_RETAINED");

    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry basePolicies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalArtifactPolicyRegistry outputPolicies = refinementPolicies();
      ArtifactControls controls = OntologyP09StorageFixture.controls(outputPolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);

      assertThatThrownBy(
              () ->
                  publishRefinedUnchecked(
                      baseModules,
                      evidenceSteps,
                      outputModules,
                      controls,
                      input,
                      effectiveCatalog))
          .isInstanceOf(RuntimeException.class);
    }
  }

  private static Object publishRefined(
      CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore inputSteps,
      CanonicalModuleArtifactStore outputModules,
      ArtifactControls controls,
      Object input,
      Object effectiveCatalog)
      throws Exception {
    Method method =
        Arrays.stream(OntologyCatalogPublisher.class.getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals("publishRefined"))
            .filter(candidate -> candidate.getParameterCount() == 4)
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "missing refinement API: OntologyCatalogPublisher.publishRefined(runId,"
                            + " controls, input, effectiveCatalog)"));
    Class<?>[] parameterTypes = method.getParameterTypes();
    if (parameterTypes[0] != AnalysisRunId.class
        || parameterTypes[1] != ArtifactControls.class
        || parameterTypes[2] != input.getClass()
        || parameterTypes[3] != effectiveCatalog.getClass()) {
      throw new AssertionError(
          "publishRefined has the wrong typed seam: " + Arrays.toString(parameterTypes));
    }
    method.setAccessible(true);
    Object publisher =
        new OntologyCatalogPublisher(inputModules, inputSteps, outputModules, controls);
    try {
      Object result = method.invoke(publisher, RUN, controls, input, effectiveCatalog);
      if (!(result instanceof OntologyPublication)) {
        throw new AssertionError(
            "publishRefined must return OntologyPublication, got "
                + (result == null ? "null" : result.getClass().getName()));
      }
      return result;
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("publishRefined failed", cause);
    }
  }

  private static Object publishRefinedUnchecked(
      CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore inputSteps,
      CanonicalModuleArtifactStore outputModules,
      ArtifactControls controls,
      Object input,
      Object effectiveCatalog) {
    try {
      return publishRefined(
          inputModules, inputSteps, outputModules, controls, input, effectiveCatalog);
    } catch (RuntimeException | Error failure) {
      throw failure;
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static Object reopenRefined(
      CanonicalModuleArtifactStore outputModules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalModuleArtifactStore refinementBaseModules,
      ModulePublicationReference checkpoint)
      throws Exception {
    Method method =
        Arrays.stream(OntologyArtifactReader.class.getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals("reopenRefined"))
            .filter(candidate -> candidate.getParameterCount() == 1)
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "missing refinement API: OntologyArtifactReader.reopenRefined(reference)"));
    if (method.getParameterTypes()[0] != ModulePublicationReference.class
        || !method.getReturnType().getName().equals(EFFECTIVE_CATALOG_TYPE)) {
      throw new AssertionError(
          "reopenRefined must be typed as (ModulePublicationReference) -> EffectiveCatalog");
    }
    method.setAccessible(true);
    try {
      Object result =
          method.invoke(
              refinementReader(outputModules, evidenceSteps, refinementBaseModules), checkpoint);
      if (result == null || !result.getClass().getName().equals(EFFECTIVE_CATALOG_TYPE)) {
        throw new AssertionError("reopenRefined returned the wrong typed value");
      }
      return result;
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("reopenRefined failed", cause);
    }
  }

  private static Object reopenRefinedUnchecked(
      CanonicalModuleArtifactStore outputModules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalModuleArtifactStore refinementBaseModules,
      ModulePublicationReference checkpoint) {
    try {
      return reopenRefined(
          outputModules, evidenceSteps, refinementBaseModules, checkpoint);
    } catch (RuntimeException | Error failure) {
      throw failure;
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static OntologyArtifactReader refinementReader(
      CanonicalModuleArtifactStore outputModules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalModuleArtifactStore refinementBaseModules)
      throws Exception {
    Constructor<OntologyArtifactReader> constructor;
    try {
      constructor =
          OntologyArtifactReader.class.getConstructor(
              CanonicalModuleArtifactStore.class,
              CanonicalAnalysisStepArtifactStore.class,
              CanonicalModuleArtifactStore.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing public OntologyArtifactReader(outputModules, evidenceSteps,"
              + " refinementBaseModules) seam",
          missing);
    }
    try {
      return constructor.newInstance(outputModules, evidenceSteps, refinementBaseModules);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("refinement reader construction failed", cause);
    }
  }

  private static ObjectNode toJson(Object effectiveCatalog) throws Exception {
    Method method = effectiveCatalog.getClass().getDeclaredMethod("toJson");
    method.setAccessible(true);
    Object value = method.invoke(effectiveCatalog);
    if (!(value instanceof ObjectNode object)) {
      throw new AssertionError("EffectiveCatalog.toJson() must return ObjectNode");
    }
    return object;
  }

  private static Object effectiveCatalog(ObjectNode wire) throws Exception {
    Class<?> type;
    try {
      type = Class.forName(EFFECTIVE_CATALOG_TYPE);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError(
          "missing refinement API: OntologyRefinementInput.EffectiveCatalog", missing);
    }
    for (String name : List.of("reopen", "fromWire", "fromJson", "of")) {
      for (Method method : type.getDeclaredMethods()) {
        if (!name.equals(method.getName())
            || !Modifier.isStatic(method.getModifiers())
            || method.getParameterCount() != 1
            || !method.getParameterTypes()[0].isAssignableFrom(ObjectNode.class)) {
          continue;
        }
        method.setAccessible(true);
        return invokeFactory(method, null, wire);
      }
    }
    for (Constructor<?> constructor : type.getDeclaredConstructors()) {
      if (constructor.getParameterCount() == 1
          && constructor.getParameterTypes()[0].isAssignableFrom(ObjectNode.class)) {
        constructor.setAccessible(true);
        return constructor.newInstance(wire);
      }
    }
    throw new AssertionError(
        "missing refinement API: EffectiveCatalog factory/constructor from ObjectNode");
  }

  private static Object invokeFactory(Method method, Object target, Object... arguments)
      throws Exception {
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
      throw new AssertionError("EffectiveCatalog factory failed", cause);
    }
  }

  private static BasePublication publishCanonicalBase(java.nio.file.Path root) throws Exception {
    java.nio.file.Files.createDirectories(root);
    Method publish =
        OntologyRefinementCanonicalBaseTest.class.getDeclaredMethod(
            "publishCatalog", java.nio.file.Path.class);
    publish.setAccessible(true);
    Object published = invokeFactory(publish, null, root);
    return new BasePublication(
        (java.nio.file.Path) accessor(published, "storeRoot"),
        (ModulePublicationReference) accessor(published, "catalogCheckpoint"),
        (SelectedSourceBasis) accessor(published, "sourceBasis"),
        (String) accessor(published, "localTaskRef"),
        (String) accessor(published, "jointTaskRef"));
  }

  private static Object refinementInput(BasePublication base) throws Exception {
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(
            "p09-canonical-base-t07-scope",
            List.of(base.localTaskRef(), base.jointTaskRef()));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("p09-canonical-base-t07-budget", 6, 2, 0);

    Object baseInput;
    try (RunStoreHandle handle = RunStoreBootstrap.open(base.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      baseInput =
          readRefinementBase(
              new OntologyArtifactReader(modules, steps),
              base.catalogCheckpoint(),
              base.sourceBasis(),
              scope,
              budget);
    }

    // The base records and source maps come from the real P09 catalog. Only the private raw
    // retention payload is synthetic, so publisher binding still verifies the actual checkpoint.
    ObjectNode wire = inputWire(baseInput);
    wire.withArray("rawArtifacts")
        .addObject()
        .put("taskRef", base.localTaskRef())
        .put("diagnostic", "SYNTHETIC_PRIVATE_RAW_RETAINED")
        .put("rawBytes", RAW_BYTES);
    return reopenInput(wire);
  }

  private static Object readRefinementBase(
      OntologyArtifactReader reader,
      ModulePublicationReference catalogCheckpoint,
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
                  "readRefinementBase",
                  ModulePublicationReference.class,
                  SelectedSourceBasis.class,
                  OntologyRefinementInput.Scope.class,
                  OntologyRefinementInput.Budget.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing public OntologyArtifactReader.readRefinementBase seam", missing);
    }
    Object result = invokeFactory(method, reader, catalogCheckpoint, sourceBasis, scope, budget);
    if (!result.getClass().getName().equals(INPUT_TYPE)) {
      throw new AssertionError("readRefinementBase must return OntologyRefinementInput");
    }
    return result;
  }

  private static Object reopenInput(ObjectNode wire) throws Exception {
    Class<?> type = Class.forName(INPUT_TYPE);
    Method reopen = type.getMethod("reopen", ObjectNode.class);
    return reopen.invoke(null, wire);
  }

  private static ObjectNode inputWire(Object input) throws Exception {
    Object value = input.getClass().getMethod("toJson").invoke(input);
    if (!(value instanceof ObjectNode object)) {
      throw new AssertionError("OntologyRefinementInput.toJson() must return ObjectNode");
    }
    return object;
  }

  private static ObjectNode effectiveCatalogWire(Object input) throws Exception {
    ObjectNode value = fixture("refined-effective-catalog.json");
    ObjectNode inputWire = inputWire(input);
    value.set("sourceBasis", inputWire.path("sourceBasis").deepCopy());
    value.set("baseCheckpoint", inputWire.path("baseCheckpoint").deepCopy());
    value.set("rawArtifacts", inputWire.path("rawArtifacts").deepCopy());
    return value;
  }

  private static ObjectNode effectiveCatalogWireWithAdditionalModelRaw(Object input)
      throws Exception {
    ObjectNode value = effectiveCatalogWire(input);
    value.withArray("rawArtifacts")
        .addObject()
        .put("taskRef", NEW_MODEL_TASK_REF)
        .put("diagnostic", NEW_MODEL_DIAGNOSTIC)
        .put("rawBytes", NEW_MODEL_RAW_BYTES);
    return value;
  }

  private static ObjectNode fixture(String name) throws IOException {
    try (InputStream input = OntologyRefinementCanonicalStoreTest.class.getResourceAsStream(
        "/refinement-v1/" + name)) {
      if (input == null) {
        throw new IOException("missing fixture: " + name);
      }
      return (ObjectNode) JSON.readTree(input);
    }
  }

  private static VerifiedCanonicalPayload payload(
      ReopenedModulePublication publication, String fileName) {
    return publication.payloads().stream()
        .filter(candidate -> candidate.descriptor().fileName().equals(fileName))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing payload: " + fileName));
  }

  private static void assertRawArtifact(
      ObjectNode catalog, int index, String taskRef, String diagnostic, String rawBytes) {
    ObjectNode raw = (ObjectNode) catalog.path("rawArtifacts").get(index);
    assertThat(raw.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(raw.path("diagnostic").asText()).isEqualTo(diagnostic);
    assertThat(raw.path("rawBytes").asText()).isEqualTo(rawBytes);
  }

  private static CanonicalArtifactPolicyRegistry refinementPolicies() {
    ObjectNode source =
        (ObjectNode) CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    ObjectNode unsigned = source.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = unsigned.withArray("policies");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-refinement-admission-v1",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-refinement-catalog-v1",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-refinement-coverage-v1",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
        "ontology-refinement-log-v1",
        "repository-knowledge-ontology-refinement",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-refinement-source-map-v1",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(CODEC.encodeCanonical(unsigned), CODEC);
  }

  private record P03NeutralSource(String text, String path) {}

  private record P09SourceMaterial(
      String bodyRef,
      String text,
      String path,
      String sha256,
      String sourceKey,
      ObjectNode sourceMap,
      ObjectNode actualInput) {}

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

  private static Object accessor(Object target, String name) throws Exception {
    Method method = target.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invokeFactory(method, target);
  }

  private record BasePublication(
      java.nio.file.Path storeRoot,
      ModulePublicationReference catalogCheckpoint,
      SelectedSourceBasis sourceBasis,
      String localTaskRef,
      String jointTaskRef) {}
}
