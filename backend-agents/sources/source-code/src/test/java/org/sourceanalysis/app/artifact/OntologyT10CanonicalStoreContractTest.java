package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialAdapter;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.OntologyAdmissionDecision;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogCodec;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogRenderer;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologySingleCheckpoint;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

class OntologyT10CanonicalStoreContractTest {
  static final ObjectMapper JSON = new ObjectMapper();
  static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  static final AnalysisRunId RUN = AnalysisRunId.parse("analysis-run:" + "1".repeat(64));

  @TempDir java.nio.file.Path temporaryDirectory;

  @Test
  void publishesThreeCanonicalSingleCheckpointFilesAndReopensFreshly() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalArtifactPolicyRegistry policies = policies(CODEC);
      ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
      CanonicalModuleArtifactStore modules = moduleStore(handle, policies, 16);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, policies, 16);
      Step05Fixture fixture = frozenStep05(modules, steps, controls, policies);
      OntologyTaskManifest manifest = manifest(fixture.corpus());
      OntologyRoundResultSet results = singleResults(manifest);

      ModulePublicationReference checkpoint =
          new OntologyCheckpointPublisher(modules)
              .publishSingles(
                  RUN, controls, fixture.stepReference(), fixture.sourceBasis(), manifest, results);
      ReopenedModulePublication raw = modules.reopen(checkpoint);
      OntologySingleCheckpoint reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenSingles(checkpoint, fixture.sourceBasis());

      assertThat(raw.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactly(
              "ontology-single-coverage.json",
              "ontology-single-results.jsonl",
              "ontology-task-manifest.json");
      assertThat(raw.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactly(
              "ontology-coverage-v1", "ontology-round-result-v1", "ontology-task-manifest-v1");
      assertThat(raw.payloads().get(1).canonicalUtf8().copyToByteArray())
          .asString(StandardCharsets.UTF_8)
          .doesNotContain("\n\n");
      assertThat(reopened.manifest().canonicalJson()).isEqualTo(manifest.canonicalJson());
      assertThat(reopened.results().outcomes()).hasSameSizeAs(results.outcomes());
      assertThat(reopened.evidencePublication()).isEqualTo(fixture.stepReference());
      assertThat(reopened.sourceBasis()).isEqualTo(fixture.sourceBasis());
      assertThat(reopened.checkpoint()).isEqualTo(checkpoint);
      assertThat(reopened.controls()).isEqualTo(controls);
    }
  }

  @Test
  void preservesOriginalRoundFailuresWhileReopeningCandidateResults() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalArtifactPolicyRegistry policies = policies(CODEC);
      ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
      CanonicalModuleArtifactStore modules = moduleStore(handle, policies, 16);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, policies, 16);
      Step05Fixture fixture = frozenStep05(modules, steps, controls, policies);
      OntologyTaskManifest manifest = manifest(fixture.corpus());
      ModulePublicationReference published =
          new OntologyCheckpointPublisher(modules)
              .publishSingles(
                  RUN,
                  controls,
                  fixture.stepReference(),
                  fixture.sourceBasis(),
                  manifest,
                  singleResults(manifest));
      ReopenedModulePublication raw = modules.reopen(published);
      JsonNode coverage =
          raw.payloads().stream()
              .filter(
                  payload ->
                      payload.descriptor().fileName().equals("ontology-single-coverage.json"))
              .map(payload -> CODEC.parseCanonical(payload.canonicalUtf8()))
              .findFirst()
              .orElseThrow();
      assertThat(coverage.path("contractState").asText()).isEqualTo("CONTRACT_INVALID");

      OntologySingleCheckpoint checkpoint =
          new OntologyCheckpointReader(modules, steps)
              .reopenSingles(published, fixture.sourceBasis());

      assertThat(checkpoint.results().outcomes())
          .extracting(OntologyJobOutcome::status)
          .containsExactly(
              OntologyJobOutcome.Status.SUCCEEDED, OntologyJobOutcome.Status.PROVIDER_FAILED);
      assertThat(checkpoint.results().outcomes().get(1).contractComplete()).isFalse();
    }
  }

  @Test
  void rejectsWrongSourceBasisAndMissingCheckpointPayloads() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalArtifactPolicyRegistry policies = policies(CODEC);
      ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
      CanonicalModuleArtifactStore modules = moduleStore(handle, policies, 16);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, policies, 16);
      Step05Fixture fixture = frozenStep05(modules, steps, controls, policies);
      OntologyTaskManifest manifest = manifest(fixture.corpus());
      OntologyRoundResultSet results = singleResults(manifest);
      ModulePublicationReference complete =
          new OntologyCheckpointPublisher(modules)
              .publishSingles(
                  RUN, controls, fixture.stepReference(), fixture.sourceBasis(), manifest, results);
      SelectedSourceBasis wrongBasis =
          EntryEvidenceCanonicalStoreContractTest.preparedBasis(
              fixture.sourceBasis().preparedSource().publication(), '0');

      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps).reopenSingles(complete, wrongBasis))
          .isInstanceOf(IllegalArgumentException.class);

      assertThatThrownBy(
              () ->
                  modules.install(
                      new ModuleInstallRequest(
                          new AnalysisStepModuleAddress(
                              RUN,
                              AnalysisStepKey.FLOW_INTERPRETATION,
                              12,
                              "ontology-single-recognizer"),
                          "v1",
                          List.of(),
                          controls,
                          ModuleCompletionStatus.SUCCEEDED,
                          List.of(),
                          List.of(
                              manifestPayload(policies, manifest),
                              resultsPayload(policies, results)))))
          .isInstanceOf(ArtifactStoreException.class);
    }
  }

  @Test
  void rejectsHistoricalWrongKindAgainstTheStep05PublisherModuleReference() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalArtifactPolicyRegistry policies = policies(CODEC);
      ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
      CanonicalModuleArtifactStore modules = moduleStore(handle, policies, 8);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, policies, 8);
      Step05Fixture fixture = frozenStep05(modules, steps, controls, policies);

      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenSingles(fixture.publisherModuleReference(), fixture.sourceBasis()))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void catalogCodecIsCanonicalAndUsesTheConsolidatorRecordStructure() throws Exception {
    ObjectNode catalog = consolidatedCatalog();
    OntologyCatalogCodec codec = new OntologyCatalogCodec();
    ImmutableBytes encoded = codec.encode(catalog);
    ObjectNode decoded = codec.decode(encoded);

    assertThat(catalog.path("records").isArray()).isTrue();
    assertThat(catalog.path("auxiliaryRecords").isArray()).isTrue();
    assertThat(catalog.path("correspondences").isArray()).isTrue();
    assertThat(catalog.path("conflicts").isArray()).isTrue();
    assertThat(catalog.path("amendments").isArray()).isTrue();
    assertThat(catalog.path("coverage").isObject()).isTrue();
    assertThat(catalog.path("isolatedFailures").isArray()).isTrue();
    assertThat(catalog.path("resolvedReferences").isArray()).isTrue();
    assertThat(catalog.has("businessEntities")).isFalse();
    assertThat(catalog.has("processes")).isFalse();
    assertThat(catalog.has("metrics")).isFalse();
    assertThat(catalog.has("unknowns")).isFalse();
    assertThat(CODEC.encodeCanonical(decoded)).isEqualTo(CODEC.encodeCanonical(catalog));
    assertThat(encoded.copyToByteArray()).isEqualTo(codec.encode(decoded).copyToByteArray());
    assertThat(decoded.toString()).doesNotContainIgnoringCase("llm", "modelResponse", "hidden");
  }

  @Test
  void rendererIsDeterministicEscapedAndKeepsSemanticStatesAndProvenanceVisible() throws Exception {
    ObjectNode catalog = consolidatedCatalog();
    ObjectNode admission = admission().toJson();
    OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();

    String markdown = renderer.markdown(catalog, admission);
    String html = renderer.html(catalog, admission);

    assertThat(markdown).isEqualTo(renderer.markdown(catalog, admission));
    assertThat(html).isEqualTo(renderer.html(catalog, admission));
    assertThat(markdown)
        .contains(
            "<Order & Customer>",
            "Submit order",
            "Order count",
            "approval required",
            "Which queue?",
            "UNCHANGED",
            "DERIVED",
            "CANDIDATE_UNREVIEWED");
    assertThat(html).contains("&lt;Order &amp; Customer&gt;").doesNotContain("<Order & Customer>");
  }

  @Test
  void admissionDecisionUsesClosedDecisionsAndDoesNotAutoApproveDifferentResponses()
      throws Exception {
    String responseFingerprint = digest("fixture-response");
    String scopeFingerprint = digest("fixture-scope");
    OntologyAdmissionDecision decision =
        new OntologyAdmissionDecision(
            responseFingerprint,
            scopeFingerprint,
            "ontology-response-v1",
            "CANDIDATE_UNREVIEWED",
            "FIXTURE_REVIEW");
    ObjectNode json = decision.toJson();

    assertThat(json.path("responseFingerprint").asText()).matches("[0-9a-f]{64}");
    assertThat(json.path("scopeFingerprint").asText()).matches("[0-9a-f]{64}");
    assertThat(json.path("contractVersion").asText()).isEqualTo("ontology-response-v1");
    assertThat(json.path("decision").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
    assertThat(json.path("reviewBasis").asText()).isEqualTo("FIXTURE_REVIEW");
    assertThat(decision.matches(responseFingerprint, scopeFingerprint, "ontology-response-v1"))
        .isTrue();
    assertThat(
            decision.matches(
                digest("different-fixture-response"), scopeFingerprint, "ontology-response-v1"))
        .isFalse();
    assertThat(decision.matches(responseFingerprint, scopeFingerprint, "other-contract")).isFalse();
    assertThatThrownBy(
            () ->
                new OntologyAdmissionDecision(
                    responseFingerprint,
                    scopeFingerprint,
                    "ontology-response-v1",
                    "UNKNOWN_DECISION",
                    "FIXTURE_REVIEW"))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void installsAllFiveCatalogFilesAndRuntimeReaderUsesTheClosedOntologyKey() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalArtifactPolicyRegistry policies = policies(CODEC);
      ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
      CanonicalModuleArtifactStore modules = moduleStore(handle, policies, 16);
      ObjectNode catalog = consolidatedCatalog();
      List<CanonicalModulePayload> payloads = catalogPayloads(policies, catalog, admission());

      InstalledModulePublication publication =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      RUN, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                  "v1",
                  List.of(),
                  controls,
                  ModuleCompletionStatus.SUCCEEDED,
                  List.of(),
                  payloads));

      assertThat(publication.artifactDescriptors())
          .extracting(ArtifactDescriptor::fileName)
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");

      ArtifactView view =
          new OntologyArtifactReader(modules)
              .read(
                  RUN,
                  publication.reference(),
                  BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
                  1_000_000);
      assertThat(view.businessOutputArtifactKey())
          .isEqualTo(BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
      assertThat(view.contentUtf8())
          .contains("ontology-catalog-v1", "records", "auxiliaryRecords")
          .doesNotContain("/private/");
      assertThatThrownBy(
              () ->
                  new OntologyArtifactReader(modules)
                      .read(
                          RUN,
                          publication.reference(),
                          BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
                          1))
          .isInstanceOf(RuntimeException.class);
      assertThatThrownBy(
              () ->
                  new OntologyArtifactReader(modules)
                      .read(
                          RUN,
                          publication.reference(),
                          BusinessOutputArtifactKey.BUSINESS_MATERIALS,
                          1_000_000))
          .isInstanceOf(RuntimeException.class);
    }
  }

  static Step05Fixture frozenStep05(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies)
      throws Exception {
    AnalysisStepPublicationReference r0 =
        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
            AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1');
    SelectedSourceBasis basis = EntryEvidenceCanonicalStoreContractTest.preparedBasis(r0, 'f');
    return frozenStep05(modules, steps, controls, policies, basis, 2);
  }

  static Step05Fixture frozenStep05(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      int entryCount)
      throws Exception {
    AnalysisStepPublicationReference r0 =
        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
            AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1');
    SelectedSourceBasis basis = EntryEvidenceCanonicalStoreContractTest.preparedBasis(r0, 'f');
    return frozenStep05(modules, steps, controls, policies, basis, entryCount);
  }

  static Step05Fixture frozenStep05(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      SelectedSourceBasis basis)
      throws Exception {
    return frozenStep05(modules, steps, controls, policies, basis, 2);
  }

  static Step05Fixture frozenStep05(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      SelectedSourceBasis basis,
      int entryCount)
      throws Exception {
    List<String> entryIds = EntryEvidenceCanonicalStoreContractTest.entryIds(entryCount);
    List<CanonicalModulePayload> payloads =
        EntryEvidenceCanonicalStoreContractTest.withSelectedBasis(
            CODEC,
            policies,
            EntryEvidenceCanonicalStoreContractTest.entryEvidencePayloads(
                CODEC, policies, entryIds),
            basis);
    return frozenStep05(modules, steps, controls, policies, basis, entryCount, payloads);
  }

  /** Installs a caller-supplied canonical entry directory against the same frozen Step05 seam. */
  static Step05Fixture frozenStep05(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      SelectedSourceBasis basis,
      int entryCount,
      List<CanonicalModulePayload> payloads)
      throws Exception {
    AnalysisStepPublicationReference r0 = basis.preparedSource().publication();
    List<String> entryIds = EntryEvidenceCanonicalStoreContractTest.entryIds(entryCount);
    InstalledModulePublication module =
        modules.install(
            EntryEvidenceCanonicalStoreContractTest.request(
                new AnalysisStepModuleAddress(
                    RUN, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                controls,
                payloads));
    AnalysisStepPublicationReference stepReference =
        steps
            .install(
                new AnalysisStepInstallRequest(
                    new AnalysisStepPublicationAddress(RUN, AnalysisStepKey.BUSINESS_FLOWS),
                    new AnalysisStepPublisherModuleProvenance(module.reference()),
                    List.of(
                        r0,
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
                    controls,
                    ModuleCompletionStatus.SUCCEEDED,
                    List.of(),
                    payloads.stream()
                        .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                        .toList(),
                    null))
            .reference();

    OntologyEvidenceCorpus corpus =
        new OntologyMaterialAdapter(modules, steps, () -> basis)
            .reopen(
                new OntologyMaterialInput(
                    stepReference, RUN, basis, controls, EntryEvidenceContract.ENTRY_SCHEMA));
    assertThat(corpus.entries()).containsOnlyKeys(entryIds.toArray(String[]::new));
    assertThat(OntologyEvidenceCorpus.sourceKeyFor(basis)).isNotBlank();
    return new Step05Fixture(stepReference, module.reference(), basis, corpus);
  }

  static OntologyTaskManifest manifest(OntologyEvidenceCorpus corpus) {
    OntologyProfile profile =
        new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 10, 20, 1_000_000, 1_000_000);
    return org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner.plan(
        corpus, profile);
  }

  static OntologyRoundResultSet singleResults(OntologyTaskManifest manifest) {
    OntologyTaskManifest.SingletonTask first = manifest.singletons().get(0);
    OntologyTaskManifest.SingletonTask second = manifest.singletons().get(1);
    return new OntologyRoundResultSet(
        List.of(
            scriptedSuccess(first.taskRef(), "SINGLE_ENTRY", emptyResponse(first.taskRef())),
            scriptedFailure(second.taskRef())));
  }

  static OntologyJobOutcome scriptedSuccess(String taskRef, String taskKind, ObjectNode response) {
    byte[] requestBytes = ("fixture-request:" + taskRef).getBytes(StandardCharsets.UTF_8);
    String requestDigest = digest(requestBytes);
    ObjectNode request =
        JSON.createObjectNode()
            .put("bytes", Base64.getEncoder().encodeToString(requestBytes))
            .put("byteCount", requestBytes.length)
            .put("canonicalDigest", requestDigest)
            .put(
                "untrustedInputJsonBase64",
                Base64.getEncoder().encodeToString("{}".getBytes(StandardCharsets.UTF_8)));
    ObjectNode preparedSnapshot =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-prepared-snapshot-v1")
            .put("taskRef", taskRef)
            .put("taskKind", taskKind)
            .set("request", request);
    ObjectNode validation =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-response-validation-v1")
            .put("contractVersion", "ontology-response-v1")
            .put("valid", true)
            .put("contractComplete", true);
    validation.putArray("errors");
    validation.putArray("warnings");
    String responseFingerprint = digest(CODEC.encodeCanonical(response).copyToByteArray());
    validation.put("responseFingerprint", responseFingerprint);
    ObjectNode metadata =
        JSON.createObjectNode()
            .put("fixture", "luna-t10")
            .put("requestStarted", true)
            .put("requestEnded", true);
    return new OntologyJobOutcome(
        taskRef,
        OntologyJobOutcome.Status.SUCCEEDED,
        true,
        response,
        validation,
        preparedSnapshot,
        requestDigest,
        digest(("fixture-source:" + taskRef).getBytes(StandardCharsets.UTF_8)),
        responseFingerprint,
        digest("fixture-scope"),
        metadata);
  }

  static OntologyJobOutcome scriptedFailure(String taskRef) {
    byte[] requestBytes = ("fixture-request:" + taskRef).getBytes(StandardCharsets.UTF_8);
    return new OntologyJobOutcome(
        taskRef,
        OntologyJobOutcome.Status.PROVIDER_FAILED,
        false,
        null,
        null,
        null,
        digest(requestBytes),
        digest(("fixture-source:" + taskRef).getBytes(StandardCharsets.UTF_8)),
        digest(new byte[0]),
        digest("fixture-scope"),
        JSON.createObjectNode()
            .put("fixture", "luna-t10")
            .put("requestStarted", true)
            .put("requestEnded", false));
  }

  static ObjectNode emptyResponse(String taskRef) {
    ObjectNode response = JSON.createObjectNode().put("taskRef", taskRef);
    ObjectNode ontology = response.putObject("ontology");
    for (String category : ontologyCategories()) {
      ontology.putArray(category);
    }
    for (String category : auxiliaryCategories()) {
      response.putArray(category);
    }
    response.putArray("correspondences");
    response.putArray("amendments");
    response
        .putObject("scopeAssessment")
        .put("summary", "Synthetic storage fixture")
        .put("conclusion", "INSUFFICIENT_EVIDENCE")
        .putArray("limitations");
    return response;
  }

  static ObjectNode rendererResponse() {
    ObjectNode response = emptyResponse("fixture-renderer-single");
    ObjectNode ontology = (ObjectNode) response.get("ontology");

    ObjectNode objectType = ontology.withArray("objectTypes").addObject();
    objectType
        .put("localId", "object-order")
        .put("name", "<Order & Customer>")
        .put("semanticState", "UNCHANGED");
    objectType.putArray("conditionRefs").add("condition-approval");
    objectType.putArray("candidateRefs");
    objectType.putArray("typeDiscriminators");

    ObjectNode process = ontology.withArray("processes").addObject();
    process
        .put("localId", "process-submit")
        .put("name", "Submit order")
        .putArray("actionRefs")
        .removeAll();
    process.putArray("conditionRefs").add("condition-approval");
    process.putArray("stages");

    ObjectNode metric = ontology.withArray("metrics").addObject();
    metric
        .put("localId", "metric-count")
        .put("name", "Order count")
        .put("semanticState", "DERIVED");
    metric.putArray("measureRefs");
    metric.putArray("operandRefs");
    metric.putArray("dimensionRefs");

    ObjectNode condition = response.withArray("conditions").addObject();
    condition
        .put("localId", "condition-approval")
        .put("condition", "approval required")
        .put("semanticState", "UNCHANGED");
    condition.putArray("childConditionRefs");
    condition.putArray("factRefs");

    ObjectNode unknown = response.withArray("unknowns").addObject();
    unknown
        .put("localId", "unknown-queue")
        .put("question", "Which queue?")
        .put("semanticState", "UNREVIEWED");

    ObjectNode location = response.withArray("locationReviews").addObject();
    location.put("locationRef", "location-orders").put("status", "UNREVIEWED");
    location.putArray("readBindings");
    location.putArray("writeBindings");
    location.putArray("quantityRefs");
    return response;
  }

  static ObjectNode consolidatedCatalog() {
    ObjectNode response = rendererResponse();
    OntologyRoundResultSet singles =
        new OntologyRoundResultSet(
            List.of(scriptedSuccess("fixture-renderer-single", "SINGLE_ENTRY", response)));
    OntologyRoundResultSet pairs =
        new OntologyRoundResultSet(
            List.of(
                scriptedSuccess(
                    "fixture-renderer-pair",
                    "ENTRY_PAIR",
                    emptyResponse("fixture-renderer-pair"))));
    return new OntologyCatalogConsolidator().consolidate(singles, pairs);
  }

  static OntologyAdmissionDecision admission() {
    return new OntologyAdmissionDecision(
        digest("fixture-response"),
        digest("fixture-scope"),
        "ontology-response-v1",
        "CANDIDATE_UNREVIEWED",
        "FIXTURE_REVIEW");
  }

  static List<CanonicalModulePayload> catalogPayloads(
      CanonicalArtifactPolicyRegistry policies,
      ObjectNode catalog,
      OntologyAdmissionDecision admission) {
    String scopeHash = digest("fixture-scope");
    String catalogHash = digest(new OntologyCatalogCodec().encode(catalog).copyToByteArray());
    ObjectNode coverage =
        JSON.createObjectNode()
            .put("sourceKey", "fixture-luna-t10")
            .put("manifestSha256", scopeHash)
            .put("executionComplete", true)
            .put("contractComplete", true)
            .put("requiredScopeComplete", false)
            .put("modelSemanticState", "CANDIDATE_UNREVIEWED")
            .put("unreviewed", true);
    ObjectNode admissionDocument =
        JSON.createObjectNode().put("catalogSha256", catalogHash).put("scopeSha256", scopeHash);
    admissionDocument.set(
        "admission",
        new OntologyAdmissionDecision(
                catalogHash,
                scopeHash,
                "ontology-response-v1",
                "CANDIDATE_UNREVIEWED",
                "FIXTURE_REVIEW")
            .toJson());
    ObjectNode pairHeader =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-round-result-v1")
            .put("artifactType", "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS")
            .put("recordKind", "HEADER");
    ObjectNode sourceHeader =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-source-map-v1")
            .put("artifactType", "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP")
            .put("recordKind", "HEADER");
    return List.of(
        standalonePayload(
            policies,
            "ontology-admission.json",
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-admission-v1",
            "repository-knowledge-ontology-admission",
            admissionDocument),
        standalonePayload(
            policies,
            "ontology-catalog.json",
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-catalog-v1",
            "repository-knowledge-ontology-catalog",
            catalog),
        standalonePayload(
            policies,
            "ontology-coverage.json",
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-coverage-v1",
            "repository-knowledge-ontology-coverage",
            coverage),
        jsonlPayload(
            policies,
            "ontology-pair-results.jsonl",
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
            "ontology-round-result-v1",
            "repository-knowledge-ontology-pair-results",
            line(pairHeader) + "\n"),
        jsonlPayload(
            policies,
            "ontology-source-map.jsonl",
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-source-map-v1",
            "repository-knowledge-ontology-source-map",
            line(sourceHeader) + "\n"));
  }

  static CanonicalModulePayload manifestPayload(
      CanonicalArtifactPolicyRegistry policies, OntologyTaskManifest manifest) {
    return standalonePayload(
        policies,
        "ontology-task-manifest.json",
        "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
        "ontology-task-manifest-v1",
        "flow-interpretation-ontology-task-manifest",
        manifest.toJson());
  }

  static CanonicalModulePayload resultsPayload(
      CanonicalArtifactPolicyRegistry policies, OntologyRoundResultSet results) {
    return jsonlPayload(
        policies,
        "ontology-single-results.jsonl",
        "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
        "ontology-round-result-v1",
        "flow-interpretation-ontology-single-results",
        roundJsonl(results));
  }

  static CanonicalModulePayload coveragePayload(
      CanonicalArtifactPolicyRegistry policies, OntologyTaskManifest manifest) {
    ObjectNode coverage =
        JSON.createObjectNode()
            .put("status", "COMPLETE")
            .put("sourceKey", manifest.sourceKey())
            .put("plannedCalls", manifest.plannedCalls());
    return standalonePayload(
        policies,
        "ontology-single-coverage.json",
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-coverage-v1",
        "flow-interpretation-ontology-coverage",
        coverage);
  }

  static List<CanonicalModulePayload> singlePayloads(
      CanonicalArtifactPolicyRegistry policies,
      OntologyTaskManifest manifest,
      OntologyRoundResultSet results) {
    return List.of(
        manifestPayload(policies, manifest),
        resultsPayload(policies, results),
        coveragePayload(policies, manifest));
  }

  static String roundJsonl(OntologyRoundResultSet results) {
    return results.outcomes().stream()
        .map(OntologyJobOutcome::toJson)
        .map(OntologyT10CanonicalStoreContractTest::line)
        .collect(java.util.stream.Collectors.joining("\n", "", "\n"));
  }

  static CanonicalModulePayload standalonePayload(
      CanonicalArtifactPolicyRegistry policies,
      String fileName,
      String artifactType,
      String schemaVersion,
      String prefix,
      ObjectNode source) {
    policies.resolve(new ArtifactPolicyKey(artifactType, schemaVersion));
    ObjectNode unsigned = source.deepCopy();
    unsigned.put("artifactType", artifactType);
    unsigned.put("schemaVersion", schemaVersion);
    String artifactId =
        prefix
            + ":"
            + digest(
                concat(
                    frame("canonical-standalone-json-artifact-id-v1"),
                    frame(schemaVersion),
                    frame(artifactType),
                    frame(CODEC.encodeCanonical(unsigned).copyToByteArray())));
    ObjectNode complete = unsigned.deepCopy().put("artifactId", artifactId);
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schemaVersion,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_JSON,
        CODEC.encodeCanonical(complete));
  }

  static CanonicalModulePayload jsonlPayload(
      CanonicalArtifactPolicyRegistry policies,
      String fileName,
      String artifactType,
      String schemaVersion,
      String prefix,
      String content) {
    policies.resolve(new ArtifactPolicyKey(artifactType, schemaVersion));
    byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
    String artifactId =
        prefix
            + ":"
            + digest(
                concat(
                    frame("canonical-jsonl-artifact-id-v1"),
                    frame(schemaVersion),
                    frame(artifactType),
                    frame(bytes)));
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schemaVersion,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_X_NDJSON,
        ImmutableBytes.copyOf(bytes));
  }

  static CanonicalArtifactPolicyRegistry policies(CanonicalJsonCodec json) {
    return CanonicalArtifactPolicyRegistry.load(policyRegistryBytes(json), json);
  }

  static ImmutableBytes policyRegistryBytes(CanonicalJsonCodec json) {
    ObjectNode unsigned =
        JSON.createObjectNode().put("schemaVersion", "artifact-policy-registry-v2");
    ArrayNode values = unsigned.putArray("policies");
    List<String[]> specifications = new ArrayList<>();
    specifications.add(
        new String[] {
          "ENTRY_EVIDENCE",
          "entry-evidence-v1",
          "entry-evidence",
          "application/json",
          "STANDALONE_JSON"
        });
    specifications.add(
        new String[] {
          "ENTRY_EVIDENCE_INDEX",
          "entry-evidence-index-v1",
          "entry-evidence-index",
          "application/json",
          "STANDALONE_JSON"
        });
    specifications.add(
        new String[] {
          "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
          "ontology-coverage-v1",
          "flow-interpretation-ontology-coverage",
          "application/json",
          "STANDALONE_JSON"
        });
    specifications.add(
        new String[] {
          "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
          "ontology-round-result-v1",
          "flow-interpretation-ontology-single-results",
          "application/x-ndjson",
          "CANONICAL_JSONL"
        });
    specifications.add(
        new String[] {
          "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
          "ontology-task-manifest-v1",
          "flow-interpretation-ontology-task-manifest",
          "application/json",
          "STANDALONE_JSON"
        });
    specifications.add(
        new String[] {
          "FRONTEND_EVIDENCE_COVERAGE",
          "frontend-evidence-coverage-v1",
          "frontend-evidence-coverage",
          "application/x-ndjson",
          "CANONICAL_JSONL"
        });
    specifications.add(
        new String[] {
          "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
          "ontology-admission-v1",
          "repository-knowledge-ontology-admission",
          "application/json",
          "STANDALONE_JSON"
        });
    specifications.add(
        new String[] {
          "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
          "ontology-catalog-v1",
          "repository-knowledge-ontology-catalog",
          "application/json",
          "STANDALONE_JSON"
        });
    specifications.add(
        new String[] {
          "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
          "ontology-coverage-v1",
          "repository-knowledge-ontology-coverage",
          "application/json",
          "STANDALONE_JSON"
        });
    specifications.add(
        new String[] {
          "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
          "ontology-round-result-v1",
          "repository-knowledge-ontology-pair-results",
          "application/x-ndjson",
          "CANONICAL_JSONL"
        });
    specifications.add(
        new String[] {
          "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
          "ontology-source-map-v1",
          "repository-knowledge-ontology-source-map",
          "application/x-ndjson",
          "CANONICAL_JSONL"
        });
    specifications.sort(
        Comparator.comparing((String[] value) -> value[0]).thenComparing(value -> value[1]));
    for (String[] specification : specifications) {
      policy(
          values,
          specification[0],
          specification[1],
          specification[2],
          specification[3],
          specification[4]);
    }
    ObjectNode document = unsigned.deepCopy();
    document.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + digest(
                concat(
                    frame("canonical-artifact-policy-registry-id-v2"),
                    frame(json.encodeCanonical(unsigned).copyToByteArray()))));
    return json.encodeCanonical(document);
  }

  static void policy(
      ArrayNode values,
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind) {
    values
        .addObject()
        .put("artifactType", artifactType)
        .put("schemaVersion", schemaVersion)
        .put("artifactIdPrefix", prefix)
        .put("mediaType", mediaType)
        .put("envelopeKind", envelopeKind)
        .put("emptyJsonlAllowed", false)
        .put("publicContentExposure", "PATH_FREE_COMPLETE_UTF8");
  }

  static List<String> ontologyCategories() {
    return List.of(
        "objectTypes",
        "identityCandidates",
        "properties",
        "relations",
        "actions",
        "rules",
        "processes",
        "dimensions",
        "measures",
        "metrics");
  }

  static List<String> auxiliaryCategories() {
    return List.of(
        "evidenceSelections",
        "facts",
        "conditions",
        "sourceBindings",
        "valueStages",
        "businessCandidates",
        "typeAssessments",
        "quantityComparisons",
        "locationReviews",
        "valueSummaries",
        "unknowns",
        "conflicts");
  }

  static CanonicalModuleArtifactStore moduleStore(
      RunStoreHandle handle, CanonicalArtifactPolicyRegistry policies, int maxFiles) {
    return new FileSystemCanonicalModuleArtifactStore(
        handle,
        CODEC,
        policies,
        new ArtifactStoreLimits(maxFiles, 16 * 1024 * 1024, 32 * 1024 * 1024, 256));
  }

  static CanonicalAnalysisStepArtifactStore stepStore(
      RunStoreHandle handle, CanonicalArtifactPolicyRegistry policies, int maxFiles) {
    return new FileSystemCanonicalAnalysisStepArtifactStore(
        handle,
        CODEC,
        policies,
        new ArtifactStoreLimits(maxFiles, 16 * 1024 * 1024, 32 * 1024 * 1024, 256));
  }

  static String line(ObjectNode value) {
    return new String(CODEC.encodeCanonical(value).copyToByteArray(), StandardCharsets.UTF_8);
  }

  static String profileIdentity(OntologyProfile profile) {
    return String.join(
        "\n",
        joined(profile.excludedMethodKeys()),
        Boolean.toString(profile.excludeConstructors()),
        joined(profile.excludedPathFragments()),
        joined(profile.specificMethodPathFragments()),
        Integer.toString(profile.ratioNumerator()),
        Integer.toString(profile.ratioDenominator()),
        Integer.toString(profile.minimumCommonFeatures()),
        Integer.toString(profile.maxSpecificFrequency()),
        Long.toString(profile.maxModelInputBytes()),
        Long.toString(profile.maxModelOutputBytes()));
  }

  static String joined(Set<String> values) {
    return values.stream().sorted().collect(java.util.stream.Collectors.joining("\u0001"));
  }

  static String stableTaskRef(String kind, String... parts) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      updateFramed(digest, kind);
      for (String part : parts) {
        updateFramed(digest, part);
      }
      return "ontology-" + kind + "-" + HexFormat.of().formatHex(digest.digest());
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  static void updateFramed(MessageDigest digest, String value) {
    byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
    digest.update(
        ByteBuffer.allocate(Integer.BYTES)
            .order(ByteOrder.BIG_ENDIAN)
            .putInt(bytes.length)
            .put(bytes)
            .array());
  }

  static String digest(String value) {
    return digest(value.getBytes(StandardCharsets.UTF_8));
  }

  static String digest(byte[] value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  static byte[] frame(String value) {
    return frame(value.getBytes(StandardCharsets.UTF_8));
  }

  static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(value.length)
        .put(value)
        .array();
  }

  static byte[] concat(byte[]... values) {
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

  record Step05Fixture(
      AnalysisStepPublicationReference stepReference,
      ModulePublicationReference publisherModuleReference,
      SelectedSourceBasis sourceBasis,
      OntologyEvidenceCorpus corpus) {}
}
