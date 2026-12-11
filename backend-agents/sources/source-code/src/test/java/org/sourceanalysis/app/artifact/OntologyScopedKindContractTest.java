package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.cli.SourceAnalysisCli;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;

/** Direct RED contracts for the closed scoped kind and prerequisite wire. */
class OntologyScopedKindContractTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final OntologyRuntimeCodec RUNTIME_CODEC = new OntologyRuntimeCodec();
  private static final List<String> KNOWN_FIXTURE_ENTRY_IDS =
      List.copyOf(EntryEvidenceCanonicalStoreContractTest.entryIds(2));
  private static final String TEST_RUN_ID =
      "analysis-run:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

  @TempDir Path temporaryDirectory;

  @org.junit.jupiter.api.BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void scopedLocalStartFreezesKindAndProtocolAcrossRequestAndV12() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture = scopedFixture("scoped-local");
    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "local",
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(0),
            "--max-starts",
            "10");

    assertQueued(start);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen = findSchema(journal(fixture), "model-job-execution-config-v12");

    AnalysisRunRequest reopened = RUNTIME_CODEC.requestFromJson(request);
    assertThat(canonical(RUNTIME_CODEC.requestJson(reopened)))
        .containsExactly(canonical(request));
    assertThat(reopened.ontologyInputs().operation())
        .isEqualTo(OntologyRunInputs.Operation.SINGLE);

    JsonNode requestInputs = request.path("ontologyInputs");
    JsonNode requestScope = requestInputs.path("scopeSelection");
    assertThat(fieldNames(requestScope))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(requestScope.path("mode").asText()).isEqualTo("FRONTEND_REGISTERED");
    assertThat(requestScope.path("readingKind").asText()).isEqualTo("LOCAL");
    assertThat(requestScope.path("prerequisiteRuns")).isEmpty();

    JsonNode orchestration = frozen.path("orchestration");
    assertThat(orchestration.path("readingKind").asText()).isEqualTo("LOCAL");
    assertThat(orchestration.path("modelProtocol").asText())
        .isEqualTo("urn:sourceanalysis:ontology-local-response-v1");
    assertThat(orchestration.path("prerequisiteRuns"))
        .isEqualTo(requestScope.path("prerequisiteRuns"));
    assertThat(orchestration.path("scope").path("mode").asText())
        .isEqualTo(requestScope.path("mode").asText());
    assertThat(orchestration.path("identity").path("scopeReceiptSha256").asText())
        .isEqualTo(requestScope.path("receiptSha256").asText());
    assertThat(sha256(orchestration.path("scope").path("receipt")))
        .isEqualTo(requestScope.path("receiptSha256").asText());

    Set<String> fullSelectedRefs = new TreeSet<>(textValues(requestInputs.path("selectedTaskRefs")));
    assertThat(fullSelectedRefs).isNotEmpty();
    assertThat(textValues(frozen.path("selectedScope").path("taskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);
    assertThat(textValues(frozen.path("useExecution").path("expandedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);

    List<JsonNode> selectedLocals = selectedTasks(frozen, fullSelectedRefs, "LOCAL");
    Set<String> stageRefs = taskRefs(selectedLocals);
    assertThat(stageRefs)
        .as("the actual frozen use manifest must select a LOCAL stage")
        .isNotEmpty();
    assertThat(stageRefs)
        .containsExactlyInAnyOrderElementsOf(
            manifestKindIntersection(
                frozen.path("useExecution").path("useManifest"), fullSelectedRefs, "LOCAL"));

    JsonNode executionBinding = frozen.path("useExecution").path("executionBinding");
    assertThat(executionBinding.isObject()).isTrue();
    assertThat(frozen.path("orchestration").path("identity").path("executionBindingSha256").asText())
        .isEqualTo(sha256(executionBinding));
    assertThat(CODEC.encodeCanonical(frozen.path("modelSettings").path("provider")))
        .isEqualTo(CODEC.encodeCanonical(fixture.config().path("modelJobs").path("provider")));
}

  @Test
  void scopedDefaultSingleQueuesLocalStageWithNullReadingKind() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture = scopedFixture("scoped-default-single");
    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(0),
            "--max-starts",
            "10");

    assertQueued(start);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen = findSchema(journal(fixture), "model-job-execution-config-v12");

    AnalysisRunRequest reopened = RUNTIME_CODEC.requestFromJson(request);
    assertThat(canonical(RUNTIME_CODEC.requestJson(reopened)))
        .containsExactly(canonical(request));
    assertThat(reopened.ontologyInputs().operation())
        .isEqualTo(OntologyRunInputs.Operation.SINGLE);

    JsonNode requestInputs = request.path("ontologyInputs");
    JsonNode requestScope = requestInputs.path("scopeSelection");
    assertThat(fieldNames(requestScope))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(requestScope.path("mode").asText()).isEqualTo("FRONTEND_REGISTERED");
    assertThat(requestScope.has("readingKind")).isTrue();
    assertThat(requestScope.path("readingKind").isNull()).isTrue();
    assertThat(requestScope.path("prerequisiteRuns")).isEmpty();

    JsonNode orchestration = frozen.path("orchestration");
    assertThat(orchestration.has("readingKind")).isTrue();
    assertThat(orchestration.path("readingKind").isNull()).isTrue();
    assertThat(orchestration.path("modelProtocol").asText())
        .isEqualTo("urn:sourceanalysis:ontology-local-response-v1");
    assertThat(orchestration.path("prerequisiteRuns"))
        .isEqualTo(requestScope.path("prerequisiteRuns"));
    assertThat(orchestration.path("scope").path("mode").asText())
        .isEqualTo(requestScope.path("mode").asText());
    assertThat(orchestration.path("identity").path("scopeReceiptSha256").asText())
        .isEqualTo(requestScope.path("receiptSha256").asText());
    assertThat(sha256(orchestration.path("scope").path("receipt")))
        .isEqualTo(requestScope.path("receiptSha256").asText());

    Set<String> fullSelectedRefs = new TreeSet<>(textValues(requestInputs.path("selectedTaskRefs")));
    assertThat(fullSelectedRefs).isNotEmpty();
    assertThat(textValues(frozen.path("selectedScope").path("taskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);
    assertThat(textValues(frozen.path("useExecution").path("expandedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);

    List<JsonNode> selectedLocals = selectedTasks(frozen, fullSelectedRefs, "LOCAL");
    Set<String> stageRefs = taskRefs(selectedLocals);
    assertThat(stageRefs)
        .as("the actual saved use manifest must select a LOCAL stage")
        .isNotEmpty();
    assertThat(stageRefs)
        .containsExactlyInAnyOrderElementsOf(
            manifestKindIntersection(
                frozen.path("useExecution").path("useManifest"), fullSelectedRefs, "LOCAL"));

    assertThat(frozen.path("orchestration").path("identity").path("executionBindingSha256").asText())
        .isEqualTo(
            sha256(frozen.path("useExecution").path("executionBinding")));
    assertThat(CODEC.encodeCanonical(frozen.path("modelSettings").path("provider")))
        .isEqualTo(CODEC.encodeCanonical(fixture.config().path("modelJobs").path("provider")));
  }

  @Test
  void scopedCatalogProtocolMapsRealSelectedKindsWithoutChangingCOnly() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture = scopedFixture("scoped-catalog-protocol");
    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(0),
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(1),
            "--max-starts",
            "10");

    assertQueued(start);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen = findSchema(journal(fixture), "model-job-execution-config-v38");

    List<String> savedSelectedRefs =
        textValues(request.path("ontologyInputs").path("selectedTaskRefs"));
    assertThat(savedSelectedRefs).as("saved v8 selected task refs").isNotEmpty();
    JsonNode useManifestNode = frozen.path("useExecution").path("useManifest");
    assertThat(useManifestNode).isInstanceOf(ObjectNode.class);
    UseTaskManifest manifest = UseTaskManifest.reopen((ObjectNode) useManifestNode);
    List<UseTaskManifest.Task> selected =
        savedSelectedRefs.stream().map(manifest::task).toList();

    Set<OntologyUseKind> nonLocalKinds = new TreeSet<>();
    for (UseTaskManifest.Task task : selected) {
      if (task.kind() != OntologyUseKind.LOCAL) nonLocalKinds.add(task.kind());
    }
    assertThat(nonLocalKinds)
        .as("actual non-LOCAL kinds from saved use manifest: %s", nonLocalKinds)
        .hasSizeGreaterThanOrEqualTo(2);

    Class<?> runtimeType =
        Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> targetType = Class.forName(runtimeType.getName() + "$Target");
    Method scopedProtocol =
        runtimeType.getDeclaredMethod(
            "scopedProtocol", targetType, OntologyUseKind.class, List.class, List.class);
    scopedProtocol.setAccessible(true);
    Object catalog = enumConstant(targetType, "CATALOG");

    assertThat((String) scopedProtocol.invoke(null, catalog, null, selected, List.of()))
        .isEqualTo("urn:sourceanalysis:ontology-scoped-catalog-v2");

    for (OntologyUseKind kind : nonLocalKinds) {
      List<UseTaskManifest.Task> singleKind =
          selected.stream().filter(task -> task.kind() == kind).toList();
      String expectedProtocol =
          switch (kind) {
            case COMPUTATION -> "urn:sourceanalysis:ontology-computation-response-v1";
            case REFERENCE -> "urn:sourceanalysis:ontology-reference-response-v2";
            case BUSINESS_BINDING -> "urn:sourceanalysis:ontology-business-binding-response-v2";
            case LOCAL -> throw new AssertionError("LOCAL is excluded from catalog kinds");
          };
      assertThat((String) scopedProtocol.invoke(null, catalog, kind, singleKind, List.of()))
          .as("protocol for actual selected kind %s", kind)
          .isEqualTo(expectedProtocol);
    }

    List<UseTaskManifest.Task> computations =
        selected.stream().filter(task -> task.kind() == OntologyUseKind.COMPUTATION).toList();
    assertThat(computations)
        .as("the saved manifest must provide an actual C-only subset; observed kinds: %s", nonLocalKinds)
        .isNotEmpty();
    assertThat((String) scopedProtocol.invoke(null, catalog, null, computations, List.of()))
        .isEqualTo("urn:sourceanalysis:ontology-computation-response-v1");
  }

  @Test
  void scopedComputationQueuesIndependentCatalogWithoutFirstCheckpoint() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture = scopedFixture("scoped-computation");
    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "computation",
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(0),
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(1),
            "--max-starts",
            "10");

    assertQueued(start);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen = findSchema(journal(fixture), "model-job-execution-config-v12");
    AnalysisRunRequest reopened = RUNTIME_CODEC.requestFromJson(request);
    assertThat(reopened.ontologyInputs().operation())
        .isEqualTo(OntologyRunInputs.Operation.CATALOG);

    JsonNode requestInputs = request.path("ontologyInputs");
    assertThat(requestInputs.path("firstRoundCheckpoint").isNull()).isTrue();
    Set<String> fullSelectedRefs = new TreeSet<>(textValues(requestInputs.path("selectedTaskRefs")));
    assertThat(fullSelectedRefs).isNotEmpty();
    assertThat(textValues(frozen.path("selectedScope").path("taskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);
    assertThat(textValues(frozen.path("useExecution").path("expandedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);

    List<JsonNode> selectedComputations = selectedTasks(frozen, fullSelectedRefs, "COMPUTATION");
    assertThat(selectedComputations)
        .as("the two known fixture entries must select an actual computation task")
        .isNotEmpty();
    assertThat(selectedComputations.stream().flatMap(task -> textValues(task.path("entryIds")).stream()).toList())
        .containsAll(KNOWN_FIXTURE_ENTRY_IDS);
    assertThat(selectedComputations)
        .allSatisfy(task -> assertThat(task.path("dependencyTaskRefs")).isEmpty());

    Set<String> stageRefs = taskRefs(selectedComputations);
    assertThat(stageRefs)
        .containsExactlyInAnyOrderElementsOf(
            manifestKindIntersection(
                frozen.path("useExecution").path("useManifest"),
                fullSelectedRefs,
                "COMPUTATION"));

    JsonNode requestScope = requestInputs.path("scopeSelection");
    JsonNode orchestration = frozen.path("orchestration");
    assertThat(requestScope.path("readingKind").asText()).isEqualTo("COMPUTATION");
    assertThat(requestScope.path("prerequisiteRuns")).isEmpty();
    assertThat(orchestration.path("readingKind").asText()).isEqualTo("COMPUTATION");
    assertThat(orchestration.path("modelProtocol").asText())
        .isEqualTo("urn:sourceanalysis:ontology-computation-response-v1");
    assertThat(orchestration.path("prerequisiteRuns"))
        .isEqualTo(requestScope.path("prerequisiteRuns"));
    assertThat(frozen.path("upstreamRefs").path("firstRoundCheckpoint").isNull()).isTrue();
}

  @Test
  void scopedKindAndPrerequisiteValidationPrecedesProvider() throws Exception {
    // Keep the negative assertions from passing merely because the current parser ignores
    // --reading-kind: this independent fixture must first prove that the scoped kind wire is recognized.
    OntologyConfiguredEntryTest.ConfigFixture recognizedKind = scopedFixture("kind-recognition");
    Invocation recognizedStart =
        invoke(
            recognizedKind.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "local",
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(0),
            "--max-starts",
            "10");
    assertQueued(recognizedStart);
    assertThat(Files.exists(recognizedKind.providerInvocationMarker())).isFalse();

    OntologyConfiguredEntryTest.ConfigFixture mismatchedTarget =
        scopedFixture("mismatched-target-kind");
    assertRejectedBeforeProvider(
        mismatchedTarget,
        "start",
        "--target",
        "ontology-catalog",
        "--scope",
        "frontend-registered",
        "--reading-kind",
        "local",
        "--include-entry",
        KNOWN_FIXTURE_ENTRY_IDS.get(0),
        "--max-starts",
        "10");

    OntologyConfiguredEntryTest.ConfigFixture unreadyReference = scopedFixture("unready-reference");
    assertRejectedBeforeProvider(
        unreadyReference,
        "start",
        "--target",
        "ontology-catalog",
        "--scope",
        "frontend-registered",
        "--reading-kind",
        "reference",
        "--include-entry",
        KNOWN_FIXTURE_ENTRY_IDS.get(0),
        "--max-starts",
        "10");

    OntologyConfiguredEntryTest.ConfigFixture unreadyBinding = scopedFixture("unready-binding");
    assertRejectedBeforeProvider(
        unreadyBinding,
        "start",
        "--target",
        "ontology-catalog",
        "--scope",
        "frontend-registered",
        "--reading-kind",
        "business-binding",
        "--include-entry",
        KNOWN_FIXTURE_ENTRY_IDS.get(0),
        "--max-starts",
        "10");

    OntologyConfiguredEntryTest.ConfigFixture arbitraryPrerequisite =
        scopedFixture("arbitrary-prerequisite");
    assertRejectedBeforeProvider(
        arbitraryPrerequisite,
        "start",
        "--target",
        "ontology-single",
        "--scope",
        "frontend-registered",
        "--reading-kind",
        "local",
        "--include-entry",
        KNOWN_FIXTURE_ENTRY_IDS.get(0),
        "--prerequisite-run",
        TEST_RUN_ID,
        "--max-starts",
        "10");
  }

  @Test
  void v8KindAndPrerequisiteIdentityIsClosedAndLegacyV7RemainsExact() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture scoped = scopedFixture("v8-closed");
    Invocation scopedStart =
        invoke(
            scoped.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(0),
            "--max-starts",
            "10");
    assertQueued(scopedStart);

    ObjectNode validV8 = findSchema(scoped.runStore(), "analysis-run-request-v8");
    AnalysisRunRequest decoded = RUNTIME_CODEC.requestFromJson(validV8);
    assertThat(canonical(RUNTIME_CODEC.requestJson(decoded)))
        .containsExactly(canonical(validV8));
    assertThat(decoded.ontologyInputs().operation())
        .isEqualTo(OntologyRunInputs.Operation.SINGLE);
    JsonNode validScope = validV8.path("ontologyInputs").path("scopeSelection");
    assertThat(fieldNames(validScope))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(validScope.has("readingKind")).isTrue();
    assertThat(validScope.path("readingKind").isNull()).isTrue();

    ObjectNode missingKind = validV8.deepCopy();
    missingKind.with("ontologyInputs").with("scopeSelection").remove("readingKind");
    assertCodecRejects(missingKind);

    ObjectNode unknownKind = validV8.deepCopy();
    unknownKind.with("ontologyInputs").with("scopeSelection").put("readingKind", "UNKNOWN");
    assertCodecRejects(unknownKind);

    ObjectNode unknownScopeField = validV8.deepCopy();
    unknownScopeField.with("ontologyInputs").with("scopeSelection").put("unexpected", true);
    assertCodecRejects(unknownScopeField);

    ObjectNode duplicateSelectedRef = validV8.deepCopy();
    ArrayNode refs = duplicateSelectedRef.with("ontologyInputs").withArray("selectedTaskRefs");
    refs.add(refs.get(0).asText());
    assertCodecRejects(duplicateSelectedRef);

    OntologyConfiguredEntryTest.ConfigFixture explicitLocal =
        scopedFixture("v8-explicit-local");
    Invocation explicitLocalStart =
        invoke(
            explicitLocal.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "local",
            "--include-entry",
            KNOWN_FIXTURE_ENTRY_IDS.get(0),
            "--max-starts",
            "10");
    assertQueued(explicitLocalStart);
    ObjectNode explicitLocalV8 = findSchema(explicitLocal.runStore(), "analysis-run-request-v8");
    assertThat(
            explicitLocalV8
                .path("ontologyInputs")
                .path("scopeSelection")
                .path("readingKind")
                .asText())
        .isEqualTo("LOCAL");

    ObjectNode mismatchedOperation = explicitLocalV8.deepCopy();
    mismatchedOperation.with("ontologyInputs").put("operation", "CATALOG");
    assertCodecRejects(mismatchedOperation);

    OntologyConfiguredEntryTest.ConfigFixture legacy =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("legacy-v7-exact"));
    Invocation legacyStart = invoke(legacy.configFile(), "start", "--target", "ontology-single");
    assertQueued(legacyStart);
    ObjectNode v7 = findSchema(legacy.runStore(), "analysis-run-request-v7");
    AnalysisRunRequest legacyRequest = RUNTIME_CODEC.requestFromJson(v7);
    ObjectNode v7RoundTrip = RUNTIME_CODEC.requestJson(legacyRequest);
    assertThat(canonical(v7RoundTrip)).containsExactly(canonical(v7));
    assertThat(v7.path("ontologyInputs").has("scopeSelection")).isFalse();

    OntologyRunInputs oldNineArgumentInputs = legacyInputs(legacyRequest.ontologyInputs());
    ObjectNode oldNineArgumentWire =
        RUNTIME_CODEC.requestJson(
            AnalysisRunRequest.ontology(oldNineArgumentInputs, legacyRequest.selectedSourceBasis()));
    assertThat(oldNineArgumentWire.path("schemaVersion").asText())
        .isEqualTo("analysis-run-request-v7");
    assertThat(oldNineArgumentWire.path("ontologyInputs").has("scopeSelection")).isFalse();
    assertThat(canonical(oldNineArgumentWire)).containsExactly(canonical(v7));
  }

  private OntologyConfiguredEntryTest.ConfigFixture scopedFixture(String name) throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve(name));
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    write(fixture.configFile(), config);
    return fixture;
  }

  private static OntologyRunInputs legacyInputs(OntologyRunInputs inputs) {
    return new OntologyRunInputs(
        inputs.operation(),
        inputs.evidenceInput(),
        inputs.navigationPublication(),
        inputs.persistencePublication(),
        inputs.profile(),
        inputs.manifestFingerprint(),
        inputs.selectedTaskRefs(),
        inputs.firstRoundCheckpoint(),
        inputs.modelExecutionConfigurationRef());
  }

  private static Set<String> taskRefs(List<JsonNode> tasks) {
    Set<String> refs = new TreeSet<>();
    for (JsonNode task : tasks) {
      if (task.path("taskRef").isTextual()) {
        refs.add(task.path("taskRef").asText());
      }
    }
    return refs;
  }

  private static Set<String> manifestKindIntersection(
      JsonNode manifest, Set<String> fullSelectedRefs, String kind) {
    Set<String> refs = new TreeSet<>();
    for (JsonNode task : manifest.path("tasks")) {
      if (fullSelectedRefs.contains(task.path("taskRef").asText())
          && kind.equals(task.path("kind").asText())) {
        refs.add(task.path("taskRef").asText());
      }
    }
    return refs;
  }

  private static List<JsonNode> selectedTasks(
      JsonNode frozen, Set<String> fullSelectedRefs, String kind) {
    List<JsonNode> tasks = new ArrayList<>();
    for (JsonNode task : frozen.path("useExecution").path("useManifest").path("tasks")) {
      if (kind.equals(task.path("kind").asText())
          && fullSelectedRefs.contains(task.path("taskRef").asText())) {
        tasks.add(task);
      }
    }
    return List.copyOf(tasks);
  }

  private static void assertCodecRejects(ObjectNode malformed) {
    assertThatThrownBy(() -> RUNTIME_CODEC.requestFromJson(malformed))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Object enumConstant(Class<?> enumType, String name) {
    @SuppressWarnings({"rawtypes", "unchecked"})
    Object value = Enum.valueOf((Class) enumType, name);
    return value;
  }

  private void assertRejectedBeforeProvider(
      OntologyConfiguredEntryTest.ConfigFixture fixture, String operation, String... options)
      throws IOException {
    Invocation result = invoke(fixture.configFile(), operation, options);
    assertThat(result.exitCode()).isNotZero();
    assertThat(result.output()).isBlank();
    assertThat(result.errors()).contains("SOURCE_ANALYSIS_FAILED");
    assertThat(schemaDocuments(fixture.runStore(), "analysis-run-request-v7")).isEmpty();
    assertThat(schemaDocuments(fixture.runStore(), "analysis-run-request-v8")).isEmpty();
    assertThat(schemaDocuments(journal(fixture), "model-job-execution-config-v12")).isEmpty();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  private static void assertQueued(Invocation invocation) {
    assertThat(invocation.exitCode()).as(invocation.errors()).isZero();
    assertThat(invocation.output()).contains("lifecycleState=QUEUED");
    assertThat(
            invocation.output().lines().filter(line -> line.startsWith("runId=")).findFirst())
        .isPresent();
  }

  private static Invocation invoke(Path config, String operation, String... options) {
    List<String> arguments = new ArrayList<>();
    arguments.add("--config");
    arguments.add(config.toString());
    arguments.add(operation);
    arguments.addAll(List.of(options));
    StringWriter output = new StringWriter();
    StringWriter errors = new StringWriter();
    int exitCode =
        SourceAnalysisCli.executeConfigured(
            arguments.toArray(String[]::new), new PrintWriter(output), new PrintWriter(errors));
    return new Invocation(exitCode, output.toString(), errors.toString());
  }

  private static Path journal(OntologyConfiguredEntryTest.ConfigFixture fixture) {
    return fixture.configFile().getParent().resolve("journal");
  }

  private static ObjectNode findSchema(Path root, String schemaVersion) throws IOException {
    List<ObjectNode> matches = schemaDocuments(root, schemaVersion);
    assertThat(matches).as("schema " + schemaVersion + " under " + root).hasSize(1);
    return matches.get(0);
  }

  private static List<ObjectNode> schemaDocuments(Path root, String schemaVersion)
      throws IOException {
    if (!Files.exists(root)) return List.of();
    try (Stream<Path> paths = Files.walk(root)) {
      return paths
          .filter(Files::isRegularFile)
          .filter(
              path -> {
                try {
                  return Files.size(path) <= 16 * 1024 * 1024;
                } catch (IOException ignored) {
                  return false;
                }
              })
          .map(OntologyScopedKindContractTest::readJson)
          .filter(value -> value != null)
          .filter(value -> schemaVersion.equals(value.path("schemaVersion").asText()))
          .toList();
    }
  }

  private static ObjectNode readJson(Path path) {
    try {
      JsonNode value = JSON.readTree(Files.readAllBytes(path));
      return value instanceof ObjectNode object ? object : null;
    } catch (IOException | RuntimeException ignored) {
      return null;
    }
  }

  private static List<String> textValues(JsonNode array) {
    if (!array.isArray()) return List.of();
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) values.add(value.asText());
    return List.copyOf(values);
  }

  private static Set<String> fieldNames(JsonNode value) {
    Set<String> fields = new TreeSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static void write(Path path, ObjectNode value) throws IOException {
    Files.write(path, CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static byte[] canonical(JsonNode value) {
    return CODEC.encodeCanonical(value).copyToByteArray();
  }

  private static String sha256(com.fasterxml.jackson.databind.JsonNode value) {
    return sha256(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private record Invocation(int exitCode, String output, String errors) {}
}
