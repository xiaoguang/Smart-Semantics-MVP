package org.sourceanalysis.app.artifact;

import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff;
import org.sourceanalysis.app.analysis.knowledge.OntologySelectedCanonicalOutcomeReader;
import org.sourceanalysis.app.analysis.knowledge.OntologySecondReadingScopePlanner;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;

/** Real configured CLI and frozen-source transport; every answer is explicitly simulated. */
class OntologyReadingDrivenConfiguredRuntimeTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final List<String> CATEGORIES = List.of("entities", "identities", "properties",
      "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics");
  @TempDir(cleanup = CleanupMode.ON_SUCCESS) Path temporaryDirectory;

  @Test
  void freshConfiguredStagesCarryOrdinaryAnswersThroughLocalReferenceAndBusinessExecution() throws Throwable {
    Fixture fixture = fixture("ordinary-configured-stages");
    Stage local = stage(fixture, "ontology-single", null, List.of());
    assertThat(local.last()).isGreaterThanOrEqualTo(local.first());
    Object localReader = freshLocalReader(fixture, local.runId(), false);
    success(localReader);
    assertThat(value(localReader, "output")).isEqualTo("fresh-reader=OK\n");
    Object wrongBasis = freshLocalReader(fixture, local.runId(), true);
    success(wrongBasis);
    assertThat(value(wrongBasis, "output")).isEqualTo("wrong-source-basis=REJECTED\n");

    Stage reference = stage(fixture, "ontology-catalog", "reference", List.of(local.runId()));
    Stage computation = stage(fixture, "ontology-catalog", "computation", List.of());
    // This is the real B execution entrance. It must consume ordinary R declarations without
    // asking the historical endpoint proof/source-match contracts to authenticate their meaning.
    Stage business = stage(fixture, "ontology-catalog", "business-binding",
        List.of(local.runId(), reference.runId(), computation.runId()));
    assertThat(capturedKinds(fixture.capture(), local)).containsOnly("LOCAL");
    assertThat(capturedKinds(fixture.capture(), reference)).containsOnly("REFERENCE");
    assertThat(capturedKinds(fixture.capture(), computation)).containsOnly("COMPUTATION");
    assertThat(capturedKinds(fixture.capture(), business)).containsOnly("BUSINESS_BINDING");
    assertThat(business.last()).as("ordinary B must reach the simulated transport")
        .isGreaterThanOrEqualTo(business.first());
    boolean nonemptyBinding = false;
    for (int index = business.first(); index <= business.last(); index++) {
      JsonNode input = capturedInput(fixture.capture(), index);
      if (!input.path("availableBindings").isEmpty()) nonemptyBinding = true;
      JsonNode raw = JSON.readTree(Files.readAllBytes(fixture.capture().resolve("exec-" + index + ".response")));
      for (JsonNode binding : raw.path("bindingResults"))
        assertThat(binding.path("ontology").size()).isEqualTo(10);
    }
    assertThat(nonemptyBinding).as("B must receive actual ordinary R relations").isTrue();
    String taskRef = JSON.readTree(Files.readAllBytes(fixture.capture().resolve("exec-" + business.first() + ".schema")))
        .at("/properties/taskRef/const").asText();
    Object result = cli(fixture, "artifact", "--run", business.runId(), "--key", "ONTOLOGY_TASK_RESULT",
        "--task-ref", taskRef, "--max-bytes", "16000000");
    success(result);
    assertThat(value(result, "output").toString()).contains("bindingResults");
  }

  @Test
  void queuedOrdinaryExecutionRejectsFrozenSourceByteDriftBeforeSimulatedDispatch() throws Throwable {
    Fixture fixture = fixture("ordinary-source-authentication");
    String run = start(fixture, "ontology-single", null, List.of());
    Path archive = Path.of(fixture.document().at("/paths/preparedSourceArchive").asText());
    Path blob;
    try (var files = Files.walk(archive)) {
      blob = files.filter(Files::isRegularFile)
          .filter(path -> path.getParent().getFileName().toString().equals("blobs"))
          .findFirst().orElseThrow();
    }
    byte[] original = Files.readAllBytes(blob);
    try {
      Files.write(blob, "fixture-only source drift".getBytes(StandardCharsets.UTF_8));
      Object rejected = cli(fixture, "execute-step", "--target", "ontology-single", "--run", run,
          "--format", "json");
      assertThat(value(rejected, "exitCode")).isNotEqualTo(0);
      assertThat(count(fixture.capture())).as("source authentication must precede simulated dispatch").isZero();
      assertThat(Files.exists(fixture.config().providerInvocationMarker())).isFalse();
      assertThat(Files.exists(fixture.capture().resolve("login-status"))).isFalse();
    } finally {
      Files.write(blob, original);
    }
  }

  @Test
  void freshLegacyNonScopedStartIsReadOnlyAndCannotRegisterOrDispatchANewRun() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("legacy-new-start-rejection");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.create(root);
    List<String> before = runFiles(fixture.runStore());
    Object rejected = helper("invokeFreshJvm",
        new Class<?>[] {Path.class, Map.class, String.class, String[].class},
        fixture.configFile(), Map.of("JAVA_TOOL_OPTIONS", "-Xmx512m"), "start",
        new String[] {"--target", "ontology-single"});
    assertThat(value(rejected, "exitCode")).as("new starts must use the frozen ordinary scoped route").isNotEqualTo(0);
    assertThat(value(rejected, "errors").toString()).contains("LEGACY_READING_MODE_READ_ONLY")
        .doesNotContain(fixture.configFile().toString());
    assertThat(value(rejected, "output").toString()).doesNotContain("runId=", "QUEUED");
    assertThat(runFiles(fixture.runStore())).isEqualTo(before);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void freshLegacyRefinementStartRejectsBeforeRegisteringOrDispatching() throws Throwable {
    Fixture fixture = fixture("legacy-refinement-start-rejection");
    Stage local = stage(fixture, "ontology-single", null, List.of());
    Stage reference = stage(fixture, "ontology-catalog", "reference", List.of(local.runId()));
    NativeSource source = nativeSource(fixture, local, reference);
    ObjectNode plan = JSON.createObjectNode().put("schemaVersion", "ontology-plan-read-review-adopt-native")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW").put("serviceTier", "default");
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(source.first()));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode(source.joint()));
    plan.putArray("tasks"); plan.putObject("readingBudget").put("maxNewStarts", 2).put("maxConcurrency", 1);
    Path file = fixture.config().configFile().getParent().resolve("legacy-native-plan.json");
    Files.write(file, CODEC.encodeCanonical(plan).copyToByteArray());
    int beforeCalls = count(fixture.capture());
    List<String> beforeRuns = runFiles(fixture.config().runStore());
    Object rejected = cli(fixture, "start", "--target", "ontology-refinement", "--refinement-plan", file.toString(), "--format", "json");
    assertThat(value(rejected, "exitCode")).isNotEqualTo(0);
    assertThat(value(rejected, "errors").toString()).contains("LEGACY_READING_MODE_READ_ONLY");
    assertThat(runFiles(fixture.config().runStore())).isEqualTo(beforeRuns);
    assertThat(count(fixture.capture())).isEqualTo(beforeCalls);
  }

  @Test
  void queuedHistoricalFirstLayerCannotDispatchItsLegacyProtocol() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("queued-legacy-dispatch-rejection");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    String run = queueHistoricalFirstLayer(fixture);
    Object rejected = helper("invokeFreshJvm", new Class<?>[] {Path.class, Map.class, String.class, String[].class},
        fixture.configFile(), Map.of("JAVA_TOOL_OPTIONS", "-Xmx512m"), "execute-step",
        new String[] {"--target", "ontology-single", "--run", run, "--format", "json"});
    assertThat(value(rejected, "exitCode")).isNotEqualTo(0);
    assertThat(value(rejected, "errors").toString()).contains("LEGACY_READING_MODE_READ_ONLY");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    try (var store = RunStoreBootstrap.open(fixture.runStore())) {
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, AnalysisRunId.parse(run)).lifecycleState().name()).isEqualTo("QUEUED");
      assertThat(RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(run))).isEmpty();
    }
  }

  @Test
  void ordinaryEmptyReferenceAndBindingPublishAsValidEmptyModelResults() throws Throwable {
    Fixture original = fixture("ordinary-empty-reference-binding");
    Map<String, String> environment = new java.util.HashMap<>(original.environment());
    environment.put("SOURCEANALYSIS_SCRIPTED_EMPTY_REFERENCE", "1");
    Fixture fixture = new Fixture(original.config(), original.document(), original.capture(), environment);
    Stage local = stage(fixture, "ontology-single", null, List.of());
    Stage reference = stage(fixture, "ontology-catalog", "reference", List.of(local.runId()));
    for (int index = reference.first(); index <= reference.last(); index++) {
      JsonNode raw = JSON.readTree(Files.readAllBytes(fixture.capture().resolve("exec-" + index + ".response")));
      assertThat(raw.at("/ontology/relations")).isEmpty();
    }
    Stage computation = stage(fixture, "ontology-catalog", "computation", List.of());
    Stage business = stage(fixture, "ontology-catalog", "business-binding",
        List.of(local.runId(), reference.runId(), computation.runId()));
    for (int index = business.first(); index <= business.last(); index++) {
      assertThat(capturedInput(fixture.capture(), index).path("availableBindings")).isEmpty();
      JsonNode raw = JSON.readTree(Files.readAllBytes(fixture.capture().resolve("exec-" + index + ".response")));
      assertThat(raw.path("bindingResults")).isEmpty();
    }
    var outcomes = reopenOrdinaryBinding(fixture, business.runId());
    assertThat(outcomes).isNotEmpty();
    for (var outcome : outcomes) {
      assertThat(outcome.structureValid()).isTrue(); assertThat(outcome.contractComplete()).isTrue();
      assertThat(outcome.response()).isPresent();
      assertThat(outcome.response().orElseThrow().toJson().path("bindingResults")).isEmpty();
      assertThat(outcome.validation().toString()).doesNotContain("NO_VALIDATED_BINDINGS");
    }
    Object task = cli(fixture, "artifact", "--run", business.runId(), "--key", "ONTOLOGY_TASK_RESULT",
        "--task-ref", outcomes.get(0).taskRef(), "--max-bytes", "8000000");
    success(task);
    assertThat(value(task, "output").toString()).contains("bindingResults");
  }

  @Test
  void actualCliPublishesTwoIndependentOrdinaryOpinionsWithoutChangingOriginalAnswers() throws Throwable {
    Fixture fixture = fixture("ordinary-two-reading-publication");
    Stage local = stage(fixture, "ontology-single", null, List.of());
    Stage reference = stage(fixture, "ontology-catalog", "reference", List.of(local.runId()));
    NativeSource source = nativeSource(fixture, local, reference);
    ObjectNode menu = JSON.createObjectNode().put("schemaVersion", "ontology-reading-driven-claim-review-questions")
        .put("materialTaskRef", source.record().at("/nativeRef/taskRef").asText())
        .put("scopeRef", source.scopeRef());
    ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "MODEL_RECORD");
    String recordRef = source.record().path("recordRef").asText();
    question.putArray("targetRefs").add(recordRef);
    question.putArray("reviewedFields").add("businessName").add("meaning");
    question.putArray("operationRefs"); question.putArray("sourceObservationRefs");
    Path root = fixture.config().configFile().getParent();
    Path menuFile = root.resolve("ordinary-review-questions.json");
    Files.write(menuFile, CODEC.encodeCanonical(menu).copyToByteArray());
    ObjectNode plan = JSON.createObjectNode().put("schemaVersion", OntologyNativeReadingHandoff.ISSUE_GUIDED_PLAN)
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW").put("serviceTier", "default")
        .put("nativeReadingRepresentation", "use-and-source-context")
        .put("nativeMemberReviewContract", "ontology-reading-driven-claim-review")
        .put("reviewPhase", "READ_CHECK_ONLY");
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(source.first()));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode(source.joint()));
    plan.putArray("tasks"); plan.putArray("selectedRecordRefs").add(recordRef);
    plan.putObject("readingBudget").put("maxNewStarts", 2).put("maxConcurrency", 1);
    plan.putObject("existingClaimQuestions").put("file", menuFile.toString())
        .put("sha256", OntologyPublicationSupport.sha256Hex(Files.readAllBytes(menuFile)));
    assertThat(plan.has("currentNativeReviewRun")).isFalse();
    Path planFile = root.resolve("ordinary-readonly-plan.json");
    Files.write(planFile, CODEC.encodeCanonical(plan).copyToByteArray());

    ObjectNode configuration = fixture.document().deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode nativeOntology = configuration.putObject("ontology");
    nativeOntology.put("materialRunId", source.materialRunId());
    nativeOntology.set("profile", fixture.document().at("/ontology/profile").deepCopy());
    ((ObjectNode) configuration.path("policies")).put("output", Path.of(
        "src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-issue-guided-native-review.json").toRealPath().toString());
    Path nativeConfig = root.resolve("ordinary-readonly-config.json");
    Files.write(nativeConfig, CODEC.encodeCanonical(configuration).copyToByteArray());
    Fixture review = new Fixture(fixture.config(), configuration, fixture.capture(), fixture.environment());
    int before = count(fixture.capture());
    List<byte[]> originalAnswers = new ArrayList<>();
    for (int index = 1; index <= before; index++) originalAnswers.add(Files.readAllBytes(fixture.capture().resolve("exec-" + index + ".response")));
    List<String> cohorts = childNames(root.resolve("journal/ontology-reading-budgets-v2"));
    Object started = cliAt(review, nativeConfig, "start", "--target", "ontology-refinement",
        "--refinement-plan", planFile.toString(), "--format", "json");
    success(started);
    assertThat(count(fixture.capture())).isEqualTo(before);
    String run = JSON.readTree(value(started, "output").toString()).path("runId").asText();
    Object executed = cliAt(review, nativeConfig, "execute-step", "--target", "ontology-refinement",
        "--refinement-plan", planFile.toString(), "--run", run, "--format", "json");
    if (!Integer.valueOf(0).equals(value(executed, "exitCode")))
      assertThat(value(executed, "exitCode")).as("%s", failureDiagnostics(review, run, "ontology-refinement", "READ_CHECK_ONLY", executed)).isEqualTo(0);
    assertThat(count(fixture.capture())).as("two readonly opinions cannot start correction").isEqualTo(before + 2);
    JsonNode readInput = capturedInput(fixture.capture(), before + 1);
    JsonNode checkInput = capturedInput(fixture.capture(), before + 2);
    JsonNode readRaw = JSON.readTree(Files.readAllBytes(fixture.capture().resolve("exec-" + (before + 1) + ".response")));
    String firstPrivateOpinion = readRaw.path("questionAnswers").elements().next().path("reason").asText();
    assertThat(Files.readString(fixture.capture().resolve("exec-" + (before + 2) + ".prompt"))).doesNotContain(firstPrivateOpinion);
    assertThat(checkInput.has("actualProposal")).isFalse(); assertThat(checkInput.has("atoms")).isFalse();
    for (String field : List.of("schemaVersion", "scopeRef", "sourceBasis", "records", "questions", "evidenceMaterial", "providedEvidence"))
      assertThat(checkInput.path(field)).as("same frozen readonly material: %s", field).isEqualTo(readInput.path(field));
    assertThat(readInput.at("/records/0/value")).isEqualTo(source.record().path("nativeValue"));
    for (int index = 1; index <= before; index++)
      assertThat(Files.readAllBytes(fixture.capture().resolve("exec-" + index + ".response"))).isEqualTo(originalAnswers.get(index - 1));
    assertThat(childNames(root.resolve("journal/ontology-reading-budgets-v2"))).isEqualTo(cohorts);
    Object reopened = cliAt(review, nativeConfig, "artifact", "--run", run, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
    success(reopened);
    JsonNode catalog = JSON.readTree(value(reopened, "output").toString());
    assertThat(catalog.path("derivedView")).isEqualTo(source.initialView());
    assertThat(catalog.at("/nativeReviewBinding/existingClaimReviewContract").asText()).isEqualTo("ontology-reading-driven-claim-review");
    assertThat(catalog.at("/nativeReviewBinding/existingClaimReviews/0/adoption").asText()).isEqualTo("NOT_APPLIED");
    assertThat(catalog.at("/nativeReviewBinding/existingClaimReviews/0/pairState").asText()).isEqualTo("AGREED");
    assertFiveNativeFiles(nativeConfig, run);
    for (String key : List.of("ONTOLOGY_VIEW_MARKDOWN", "ONTOLOGY_VIEW_HTML")) {
      Object exported = cliAt(review, nativeConfig, "artifact", "--run", run, "--key", key, "--max-bytes", "8000000");
      success(exported);
      if ("ONTOLOGY_VIEW_HTML".equals(key))
        assertThat(value(exported, "output").toString()).contains("id=\"experiment-data\"", "id=\"historical\"", "data-panel=\"panorama\"");
      assertThat(value(exported, "output").toString()).contains("NOT_APPLIED", "AGREED", "UNRESOLVED");
    }
    assertThat(count(fixture.capture())).as("exports must not dispatch another model job").isEqualTo(before + 2);
  }

  @Test
  void generatedAllRecordPlanExecutesThroughTheCurrentReaderAndFormalHtmlExport() throws Throwable {
    Fixture fixture = fixture("generated-all-records");
    Stage local = stage(fixture, "ontology-single", null, List.of());
    Stage reference = stage(fixture, "ontology-catalog", "reference", List.of(local.runId()));
    NativeSource source = nativeSource(fixture, local, reference);
    Path root = fixture.config().configFile().getParent();
    ObjectNode configuration = fixture.document().deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode ontology = configuration.putObject("ontology");
    ontology.put("materialRunId", source.materialRunId());
    ontology.set("profile", fixture.document().at("/ontology/profile").deepCopy());
    ((ObjectNode) configuration.path("policies")).put("output", Path.of(
        "src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-issue-guided-native-review.json").toRealPath().toString());
    Path config = root.resolve("all-records-config.json");
    Files.write(config, CODEC.encodeCanonical(configuration).copyToByteArray());
    Fixture review = new Fixture(fixture.config(), configuration, fixture.capture(), fixture.environment());
    ObjectNode selection=JSON.createObjectNode().put("jointRun",reference.runId())
        .put("ordinaryReviewScope","ALL_MODEL_RECORDS").put("serviceTier","fast");
    selection.putObject("readingBudget").put("maxNewStarts",6).put("maxConcurrency",1);
    Path request=root.resolve("all-records-request.json");Files.write(request,CODEC.encodeCanonical(selection).copyToByteArray());
    int before=count(fixture.capture());
    Object prepared=cliAt(review,config,"inspect","--run",local.runId(),"--prepare-second-reading-plan",request.toString(),"--format","json");
    success(prepared);
    Path plan=root.resolve("all-records-plan.json");
    Files.writeString(plan,value(prepared,"output").toString());
    assertThat(JSON.readTree(Files.readAllBytes(plan)).path("ordinaryInputRepresentation").asText())
        .isEqualTo(OntologyRefinementMaterial.SAVED_MODEL_WITH_ENDPOINT_DEFINITIONS);
    assertThat(count(fixture.capture())).isEqualTo(before);
    Object started=cliAt(review,config,"start","--target","ontology-refinement","--refinement-plan",plan.toString(),"--format","json");
    success(started);String run=JSON.readTree(value(started,"output").toString()).path("runId").asText();
    Object executed=cliAt(review,config,"execute-step","--target","ontology-refinement","--refinement-plan",plan.toString(),"--run",run,"--format","json");
    if (!Integer.valueOf(0).equals(value(executed,"exitCode")))
      assertThat(value(executed,"exitCode")).as("%s",failureDiagnostics(review,run,"ontology-refinement","READ_CHECK_ONLY",executed)).isEqualTo(0);
    assertThat(count(fixture.capture())-before).isBetween(2,6);
    int after=count(fixture.capture());
    var originalInputs = new java.util.HashMap<String, JsonNode>();
    for (int index = 1; index <= before; index++) {
      JsonNode original = capturedInput(fixture.capture(), index);
      originalInputs.put(original.at("/task/taskRef").asText(), original);
    }
    boolean originalAddressSeen = false;
    boolean unresolvedEndpointSeen = false;
    for (int index = before + 1; index <= after; index++) {
      JsonNode input = capturedInput(fixture.capture(), index);
      assertThat(input.path("records")).isNotEmpty();
      String owner = input.at("/records/0/nativeRef/taskRef").asText();
      assertThat(input.path("evidenceMaterial")).isEqualTo(originalInputs.get(owner));
      assertThat(input.path("evidenceMaterial").has("manifest")).isFalse();
      JsonNode endpoints = input.at("/providedEvidence/endpointDefinitions");
      assertThat(endpoints.isArray()).isTrue();
      for (JsonNode endpoint : endpoints) {
        for (JsonNode use : endpoint.path("usedAt")) {
          assertThat(input.at(use.asText())).isEqualTo(endpoint.path("nativeRef"));
        }
        if (endpoint.has("businessName")) {
          JsonNode definition = input.at(endpoint.path("definitionPath").asText());
          assertThat(endpoint.path("businessName")).isEqualTo(definition.path("businessName"));
          assertThat(endpoint.path("meaning")).isEqualTo(definition.path("meaning"));
        } else if (endpoint.path("nativeRef").isNull()) {
          // The scripted first layer declares null endpoints. The second layer must not invent definitions.
          assertThat(endpoint.path("state").asText()).isEqualTo("INVALID_REFERENCE");
          assertThat(endpoint.has("definitionPath")).isFalse();
          unresolvedEndpointSeen = true;
        }
      }
      for (JsonNode row : input.path("records")) {
        JsonNode originalRecord = null;
        for (JsonNode candidate : source.directory().path("records"))
          if (candidate.path("recordRef").equals(row.path("recordRef"))) originalRecord = candidate;
        assertThat(originalRecord).isNotNull();
        assertThat(row.path("nativeRef")).isEqualTo(originalRecord.path("nativeRef"));
        assertThat(row.path("value")).isEqualTo(originalRecord.path("nativeValue"));
        assertThat(row.has("evidence")).isFalse();
        if (row.path("recordRef").equals(source.record().path("recordRef"))) {
          assertThat(row.path("nativeRef")).isEqualTo(source.record().path("nativeRef"));
          assertThat(row.path("value")).isEqualTo(source.record().path("nativeValue"));
          originalAddressSeen = true;
        }
      }
    }
    assertThat(originalAddressSeen).isTrue();
    assertThat(unresolvedEndpointSeen).isTrue();
    Object catalog=cliAt(review,config,"artifact","--run",run,"--key","ONTOLOGY_CATALOG","--max-bytes","8000000");
    success(catalog);
    assertThat(JSON.readTree(value(catalog,"output").toString()).path("derivedView")).isEqualTo(source.initialView());
    Object exported=cliAt(review,config,"artifact","--run",run,"--key","ONTOLOGY_VIEW_HTML","--max-bytes","8000000");
    success(exported);
    assertThat(value(exported,"output").toString()).contains("id=\"experiment-data\"","data-panel=\"panorama\"","NOT_APPLIED");
    assertThat(count(fixture.capture())).isEqualTo(after);
  }

  @Test
  void freshFastFirstLayerStartReopensItsExactFrozenSixSlotBudget() throws Throwable {
    Fixture fixture=fixture("fresh-fast-cohort");
    var args=new ArrayList<String>(List.of("--target","ontology-single","--scope","frontend-registered",
        "--max-starts","2000","--service-tier","fast","--format","json"));
    for(String entry:EntryEvidenceCanonicalStoreContractTest.entryIds(2))args.addAll(List.of("--include-entry",entry));
    Object started=cli(fixture,"start",args.toArray(String[]::new));success(started);
    String run=JSON.readTree(value(started,"output").toString()).path("runId").asText();
    try(var store=RunStoreBootstrap.open(fixture.config().runStore())) {
      var request=RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store,AnalysisRunId.parse(run)).request();
      Path frozen=Path.of(fixture.document().at("/paths/journalDirectory").asText()).resolve("ontology-configurations")
          .resolve(request.ontologyInputs().modelExecutionConfigurationRef().sha256().value()+".json");
      JsonNode budget=CODEC.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(frozen))).at("/orchestration/budget");
      assertThat(budget.path("maxStarts").asInt()).isEqualTo(2000);
      assertThat(budget.path("cohortMaxConcurrency").asInt()).isEqualTo(6);
    }
    assertThat(count(fixture.capture())).isZero();
    Object executed=cli(fixture,"execute-step","--target","ontology-single","--run",run,"--format","json");
    if(!Integer.valueOf(0).equals(value(executed,"exitCode")))
      assertThat(value(executed,"exitCode")).as("%s",failureDiagnostics(fixture,run,"ontology-single",null,executed)).isEqualTo(0);
    assertThat(count(fixture.capture())).isPositive();
    success(cli(fixture,"inspect","--run",run,"--format","json"));
  }

  private static List<String> runFiles(Path store) throws Exception {
    Path runs = store.resolve("analysis-runs");
    if (!Files.isDirectory(runs)) return List.of();
    try (var files = Files.walk(runs)) {
      return files.filter(Files::isRegularFile).map(runs::relativize).map(Path::toString).sorted().toList();
    }
  }

  /** Build a saved historical request through its original preparation seam, never the new CLI start. */
  private static String queueHistoricalFirstLayer(OntologyConfiguredEntryTest.ConfigFixture fixture) throws Throwable {
    Object configuration = helper("configuredConfiguration", new Class<?>[] {Path.class}, fixture.configFile());
    Object opened = helper("configuredStores", new Class<?>[] {Object.class}, configuration);
    try (AutoCloseable ignored = (AutoCloseable) opened) {
      Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
      Class<?> target = Class.forName(runtime.getName() + "$Target");
      Object single = java.util.Arrays.stream(target.getEnumConstants()).filter(value -> value.toString().equals("SINGLE")).findFirst().orElseThrow();
      Method prepare = runtime.getDeclaredMethod("prepareUseTaskReadings", configuration.getClass(), opened.getClass(), target, ModulePublicationReference.class);
      prepare.setAccessible(true);
      Object prepared;
      try { prepared = prepare.invoke(null, configuration, opened, single, null); }
      catch (InvocationTargetException failure) { throw failure.getCause(); }
      Method write = runtime.getDeclaredMethod("writeFrozen", configuration.getClass(), ObjectNode.class); write.setAccessible(true);
      ArtifactReference frozen = (ArtifactReference) write.invoke(null, configuration, (ObjectNode) value(prepared, "frozen"));
      Method inputs = prepared.getClass().getDeclaredMethod("inputs", ArtifactReference.class); inputs.setAccessible(true);
      var historicalInputs = (org.sourceanalysis.app.runtime.OntologyRunInputs) inputs.invoke(prepared, frozen);
      var basis = (org.sourceanalysis.app.runtime.SelectedSourceBasis) value(prepared, "sourceBasis");
      RunStoreHandle store = (RunStoreHandle) value(opened, "store");
      return new org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent(store)
          .start(org.sourceanalysis.app.runtime.AnalysisRunRequest.ontology(historicalInputs, basis)).runId().value();
    }
  }

  private static List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome>
      reopenOrdinaryBinding(Fixture fixture, String run) throws Throwable {
    Object configuration = helper("configuredConfiguration", new Class<?>[] {Path.class}, fixture.config().configFile());
    Object opened = helper("configuredStores", new Class<?>[] {Object.class}, configuration);
    try (AutoCloseable ignored = (AutoCloseable) opened) {
      RunStoreHandle store = (RunStoreHandle) value(opened, "store");
      var output = RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(run)).orElseThrow().ontologyOutput();
      var request = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(run)).request();
      var verifier = org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime.scopedProjectionVerifier(store,
          Path.of(fixture.document().at("/paths/journalDirectory").asText()));
      return new org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader(
          (CanonicalModuleArtifactStore) value(opened, "outputModules"),
          (CanonicalAnalysisStepArtifactStore) value(opened, "evidenceSteps"), null, verifier)
          .reopenScopedCatalog(output.catalogCheckpoint(), request.selectedSourceBasis()).publishedOutcomes();
    }
  }

  private static NativeSource nativeSource(Fixture fixture, Stage local, Stage reference) throws Throwable {
    Object configuration = helper("configuredConfiguration", new Class<?>[] {Path.class}, fixture.config().configFile());
    Object opened = helper("configuredStores", new Class<?>[] {Object.class}, configuration);
    try (AutoCloseable ignored = (AutoCloseable) opened) {
      RunStoreHandle store = (RunStoreHandle) value(opened, "store");
      var firstRequest = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(local.runId())).request();
      var jointRequest = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(reference.runId())).request();
      var first = RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(local.runId())).orElseThrow().ontologyOutput().singleCheckpoint();
      var joint = RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(reference.runId())).orElseThrow().ontologyOutput().catalogCheckpoint();
      var modules = (CanonicalModuleArtifactStore) value(opened, "outputModules");
      String sourceKey = OntologyPublicationSupport.sourceKeyFor(firstRequest.selectedSourceBasis());
      var graph = OntologyNativeReadingHandoff.authenticateTaskGraph(modules, first, sourceKey);
      Set<String> localRefs = new java.util.TreeSet<>(), referenceRefs = new java.util.TreeSet<>();
      for (JsonNode task : graph.toJson().path("tasks")) {
        String ref = task.path("taskRef").asText();
        if ("LOCAL".equals(task.path("kind").asText()) && firstRequest.ontologyInputs().selectedTaskRefs().contains(ref)) localRefs.add(ref);
        if ("REFERENCE".equals(task.path("kind").asText()) && jointRequest.ontologyInputs().selectedTaskRefs().contains(ref)) referenceRefs.add(ref);
      }
      assertThat(localRefs).isNotEmpty(); assertThat(referenceRefs).isNotEmpty();
      String receipt = firstRequest.ontologyInputs().scopeSelection().receiptSha256();
      assertThat(jointRequest.ontologyInputs().scopeSelection().receiptSha256()).isEqualTo(receipt);
      var selections = List.of(
          OntologySelectedCanonicalOutcomeReader.openWithFailedDispositions(modules, first, localRefs, sourceKey, receipt),
          OntologySelectedCanonicalOutcomeReader.openWithFailedDispositions(modules, joint, referenceRefs, sourceKey, receipt));
      Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
      Method readerFactory = runtime.getDeclaredMethod("refinementSourceReader", opened.getClass()); readerFactory.setAccessible(true);
      var sourceReader = (PreparedVerifiedSourceTextReader) readerFactory.invoke(null, opened);
      Path journal = Path.of(fixture.document().at("/paths/journalDirectory").asText());
      var handoff = OntologyNativeReadingHandoff.authenticateIssueGuided(selections,
          firstRequest.selectedSourceBasis(), sourceReader, journal, true);
      ObjectNode selected = null;
      for (JsonNode record : handoff.directory().path("records")) {
        if ("entities".equals(record.path("category").asText())
            && localRefs.contains(record.at("/nativeRef/taskRef").asText())) {
          selected = (ObjectNode) record; break;
        }
      }
      assertThat(selected).as("actual native LOCAL record from the authenticated directory").isNotNull();
      ObjectNode scopes = OntologyReviewedComposition.selectExactMemberReviewScopes(
          OntologySecondReadingScopePlanner.plan(handoff, graph), List.of(selected.path("recordRef").asText()));
      assertThat(scopes.path("scopes")).hasSize(1);
      ObjectNode firstFrozen = (ObjectNode) helper("frozenFor",
          new Class<?>[] {Path.class, org.sourceanalysis.app.runtime.AnalysisRunRequest.class}, journal, firstRequest);
      ObjectNode jointFrozen = (ObjectNode) helper("frozenFor",
          new Class<?>[] {Path.class, org.sourceanalysis.app.runtime.AnalysisRunRequest.class}, journal, jointRequest);
      assertThat(firstFrozen.at("/orchestration/budget/cohortId")).isEqualTo(jointFrozen.at("/orchestration/budget/cohortId"));
      return new NativeSource(first, joint, selected.deepCopy(), scopes.at("/scopes/0/scopeRef").asText(),
          handoff.currentView(), firstRequest.ontologyInputs().evidenceInput().expectedRunId().value(), handoff.directory());
    }
  }

  private static List<String> childNames(Path directory) throws Exception {
    try (var children = Files.list(directory)) { return children.map(path -> path.getFileName().toString()).sorted().toList(); }
  }

  private static void assertFiveNativeFiles(Path configFile, String run) throws Throwable {
    Object configuration = helper("configuredConfiguration", new Class<?>[] {Path.class}, configFile);
    Object opened = helper("configuredStores", new Class<?>[] {Object.class}, configuration);
    try (AutoCloseable ignored = (AutoCloseable) opened) {
      RunStoreHandle store = (RunStoreHandle) value(opened, "store");
      var output = RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(run)).orElseThrow().ontologyOutput();
      var publication = ((CanonicalModuleArtifactStore) value(opened, "outputModules")).reopen(output.catalogCheckpoint());
      assertThat(publication.payloads()).extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder("ontology-catalog.json", "ontology-coverage.json", "ontology-admission.json",
              "ontology-refinement.jsonl", "ontology-source-map.jsonl");
    }
  }

  private Fixture fixture(String name) throws Throwable {
    return fixture(name, OntologyRequestFactory.SCOPED_READING_PROJECTION);
  }

  private Fixture fixture(String name, String projectionRule) throws Throwable {
    String retained = System.getProperty("sourceanalysis.readingDriven.fixtureOutput");
    Path root;
    if (retained == null) root = temporaryDirectory.toRealPath().resolve(name);
    else {
      Path directory = Path.of(retained).toAbsolutePath().normalize();
      Files.createDirectories(directory);
      root = Files.createDirectory(directory.resolve(name));
    }
    var config = "ontology-model-reading-with-source-labels".equals(projectionRule)
        ? OntologyConfiguredEntryTest.ConfigFixture.createCompleteWithDistinctFrontendFallback(root)
        : OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    helper("installActualTransport", new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class},
        config, capture);
    String oldResponder = "org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex";
    String script = Files.readString(config.providerExecutable());
    assertThat(script).contains(oldResponder);
    script = script.replace(" -cp ", " -Xmx256m -cp ")
        .replace(oldResponder, "'" + ScriptedOrdinaryCodex.class.getName() + "'");
    Files.writeString(config.providerExecutable(), script);
    ObjectNode document = (ObjectNode) JSON.readTree(Files.readAllBytes(config.configFile()));
    document.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("ordinary-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json"), policy);
    ((ObjectNode) document.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) document.path("ontology");
    ontology.putArray("selectedSingleTaskRefs"); ontology.putArray("selectedPairTaskRefs");
    ontology.put("modelEvidenceProjection", projectionRule);
    Files.write(config.configFile(), CODEC.encodeCanonical(document).copyToByteArray());
    Map<String, String> environment = Map.of("P11_CODEX_HOME", Files.createDirectories(root.resolve("fake-home")).toString(),
        "P11_CAPTURE_FAKE_STDERR", "1", "JAVA_TOOL_OPTIONS", "-Xmx512m");
    if ("ontology-model-reading-with-source-labels".equals(projectionRule)) {
      environment = new java.util.LinkedHashMap<>(environment);
      environment.put("SOURCE_ANALYSIS_FRONTEND_NODE", ((Path) helper("resolveWorkingNodeExecutable", new Class<?>[0])).toString());
    }
    String declaration = System.getProperty("sourceanalysis.test.ordinary-runtime-declaration");
    if (declaration != null) {
      environment = new java.util.LinkedHashMap<>(environment);
      environment.put("SOURCE_ANALYSIS_RUNTIME_DECLARATION", declaration);
      environment.put("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256", java.util.HexFormat.of().formatHex(
          java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(Path.of(declaration)))));
    }
    return new Fixture(config, document, capture, environment);
  }

  private Stage stage(Fixture fixture, String target, String kind, List<String> priors) throws Throwable {
    int before = count(fixture.capture());
    String run = start(fixture, target, kind, priors);
    Object executed = cli(fixture, "execute-step", "--target", target, "--run", run, "--format", "json");
    if (!Integer.valueOf(0).equals(value(executed, "exitCode"))) {
      assertThat(value(executed, "exitCode")).as("%s", failureDiagnostics(fixture, run, target, kind, executed))
          .isEqualTo(0);
    }
    JsonNode result = JSON.readTree(value(executed, "output").toString());
    assertThat(result.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(result.path("execution").asBoolean()).isTrue();
    assertThat(result.path("contract").asBoolean()).isTrue();
    int after = count(fixture.capture());
    for (int index = before + 1; index <= after; index++) {
      JsonNode schema = JSON.readTree(Files.readAllBytes(fixture.capture().resolve("exec-" + index + ".schema")));
      OntologyUseKind actualKind = OntologyUseKind.valueOf(schema.at("/properties/kind/const").asText());
      assertThat(schema.path("$id").asText()).isEqualTo(OntologyUseWireContract.readingDrivenSchemaId(actualKind));
      JsonNode input = capturedInput(fixture.capture(), index);
      assertThat(input.path("bodyStore")).isNotEmpty();
      assertThat(input.at("/task/taskRef").asText()).isEqualTo(schema.at("/properties/taskRef/const").asText());
      assertThat(Files.isRegularFile(fixture.capture().resolve("exec-" + index + ".response"))).isTrue();
    }
    return new Stage(run, before + 1, after);
  }

  private String start(Fixture fixture, String target, String kind, List<String> priors) throws Throwable {
    int before = count(fixture.capture());
    List<String> args = new ArrayList<>(List.of("--target", target, "--scope", "frontend-registered"));
    if (kind != null) args.addAll(List.of("--reading-kind", kind));
    int entryCount = "ontology-model-reading-with-source-labels".equals(
        fixture.document().at("/ontology/modelEvidenceProjection").asText()) ? 3 : 2;
    for (String entry : EntryEvidenceCanonicalStoreContractTest.entryIds(entryCount)) args.addAll(List.of("--include-entry", entry));
    for (String prior : priors) args.addAll(List.of("--prerequisite-run", prior));
    args.addAll(List.of("--max-starts", "64"));
    Object started = cli(fixture, "start", args.toArray(String[]::new));
    success(started);
    assertThat(count(fixture.capture())).as("fresh start cannot dispatch the simulated provider").isEqualTo(before);
    String run = value(started, "output").toString().lines().filter(line -> line.startsWith("runId="))
        .findFirst().orElseThrow().substring(6);
    var persisted = (PersistedAnalysisRunRequest) helper("reopenRequest", new Class<?>[] {Path.class, String.class},
        fixture.config().configFile(), run);
    ObjectNode frozen = (ObjectNode) helper("frozenFor", new Class<?>[] {Path.class, org.sourceanalysis.app.runtime.AnalysisRunRequest.class},
        fixture.config().configFile().getParent().resolve("journal"), persisted.request());
    assertThat(frozen.at("/firstLayerRules/validationPolicy").asText())
        .isEqualTo(OntologyRequestFactory.READING_DRIVEN_LITERAL_EVIDENCE_VALIDATION);
    return run;
  }

  private static JsonNode capturedInput(Path capture, int index) throws Exception {
    String prompt = Files.readString(capture.resolve("exec-" + index + ".prompt"));
    String marker = "结构化输入：\n";
    return JSON.readTree(prompt.substring(prompt.indexOf(marker) + marker.length(),
        prompt.lastIndexOf("\n\n只返回与提供 JSON Schema")));
  }

  private static List<String> capturedKinds(Path capture, Stage stage) throws Exception {
    List<String> kinds = new ArrayList<>();
    for (int index = stage.first(); index <= stage.last(); index++)
      kinds.add(JSON.readTree(Files.readAllBytes(capture.resolve("exec-" + index + ".schema")))
          .at("/properties/kind/const").asText());
    assertThat(kinds).isNotEmpty();
    return kinds;
  }

  private static int count(Path capture) throws Exception {
    Path sequence = capture.resolve("sequence");
    return Files.exists(sequence) ? Integer.parseInt(Files.readString(sequence).trim()) : 0;
  }

  private static Object cli(Fixture fixture, String operation, String... arguments) throws Throwable {
    if (fixture.environment().containsKey("SOURCE_ANALYSIS_RUNTIME_DECLARATION"))
      return OntologyPinnedRuntimeCliTest.invoke(fixture.config().configFile(), fixture.environment(), operation, arguments);
    return helper("invokeFreshJvm", new Class<?>[] {Path.class, Map.class, String.class, String[].class},
        fixture.config().configFile(), fixture.environment(), operation, arguments);
  }

  private static Object cliAt(Fixture fixture, Path configuration, String operation, String... arguments) throws Throwable {
    if (fixture.environment().containsKey("SOURCE_ANALYSIS_RUNTIME_DECLARATION"))
      return OntologyPinnedRuntimeCliTest.invoke(configuration, fixture.environment(), operation, arguments);
    return helper("invokeFreshJvm", new Class<?>[] {Path.class, Map.class, String.class, String[].class},
        configuration, fixture.environment(), operation, arguments);
  }

  private static String failureDiagnostics(Fixture fixture, String run, String target, String kind,
      Object invocation) throws Throwable {
    String output = value(invocation, "output").toString();
    String cause = "<no saved execution observation reference>";
    try {
      JsonNode reported = JSON.readTree(output);
      String reference = reported.path("executionObservationRef").asText();
      String prefix = "ontology-run-observation:";
      if (reference.startsWith(prefix) && reference.substring(prefix.length()).matches("[0-9a-f]{64}")) {
        Path observation = Path.of(fixture.document().at("/paths/journalDirectory").asText())
            .resolve("model-jobs").resolve(run.substring("analysis-run:".length()))
            .resolve("ontology-run-observation").resolve(reference.substring(prefix.length()))
            .resolve("reviewed-result.json");
        JsonNode saved = JSON.readTree(Files.readAllBytes(observation));
        cause = saved.path("privateCause").asText("<observation contains no private cause>");
      }
    } catch (Exception unavailable) {
      cause = "<saved observation unavailable: " + unavailable.getClass().getSimpleName() + ">";
    }
    return "Actual configured CLI stage=" + target + "/" + kind + ", run=" + run
        + "\nretained fixture=" + fixture.config().configFile().getParent()
        + "\nstdout: " + output + "\nstderr: " + value(invocation, "errors")
        + "\nSaved private cause (test-only):\n" + cause;
  }

  private static Invocation freshLocalReader(Fixture fixture, String run, boolean wrongBasis) throws Exception {
    List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-Xmx512m", "-cp", System.getProperty("java.class.path"), OntologyScopedLocalFreshReaderProbe.class.getName(),
        fixture.config().configFile().toString(), run));
    if (wrongBasis) command.add("wrong-source-basis");
    Path stdout = Files.createTempFile(fixture.capture(), "reader-", ".stdout");
    Path stderr = Files.createTempFile(fixture.capture(), "reader-", ".stderr");
    Process child = new ProcessBuilder(command).redirectOutput(stdout.toFile()).redirectError(stderr.toFile()).start();
    try {
      assertThat(child.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)).as("bounded independent LOCAL reader").isTrue();
      return new Invocation(child.exitValue(), Files.readString(stdout), Files.readString(stderr));
    } finally {
      if (child.isAlive()) {
        child.destroyForcibly(); child.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
      }
    }
  }

  private static void success(Object invocation) throws Throwable {
    assertThat(value(invocation, "exitCode")).as("stdout: %s\nstderr: %s", value(invocation, "output"), value(invocation, "errors"))
        .isEqualTo(0);
  }

  private static Object value(Object record, String name) throws Throwable {
    Method accessor = record.getClass().getDeclaredMethod(name); accessor.setAccessible(true);
    return accessor.invoke(record);
  }

  private static Object helper(String name, Class<?>[] types, Object... arguments) throws Throwable {
    Method method = OntologyUseConfiguredRuntimeTest.class.getDeclaredMethod(name, types); method.setAccessible(true);
    try { return method.invoke(null, arguments); }
    catch (InvocationTargetException failure) { throw failure.getCause(); }
  }

  private record Fixture(OntologyConfiguredEntryTest.ConfigFixture config, ObjectNode document,
      Path capture, Map<String, String> environment) {}
  private record Stage(String runId, int first, int last) {}
  private record Invocation(int exitCode, String output, String errors) {}
  private record NativeSource(ModulePublicationReference first, ModulePublicationReference joint,
      ObjectNode record, String scopeRef, ObjectNode initialView, String materialRunId, ObjectNode directory) {}

  /** Fixed neutral simulation. Unexpected schemas fail the child; there is no provider fallback. */
  public static final class ScriptedOrdinaryCodex {
    public static void main(String[] arguments) throws Exception {
      if (arguments.length != 3) throw new IllegalArgumentException("schema, output, prompt required");
      JsonNode schema = JSON.readTree(Files.readAllBytes(Path.of(arguments[0])));
      String readonlyContract = "ontology-reading-driven-claim-review-response";
      if (readonlyContract.equals(schema.at("/properties/schemaVersion/const").asText())) {
        ObjectNode response = JSON.createObjectNode().put("schemaVersion", readonlyContract)
            .put("taskRef", schema.at("/properties/taskRef/const").asText());
        ObjectNode answers = response.putObject("questionAnswers");
        schema.at("/properties/questionAnswers/properties").fieldNames().forEachRemaining(key -> {
          ObjectNode answer = answers.putObject(key).put("conclusion", "UNRESOLVED")
              .put("reason", "SIMULATED_PRIVATE_OPINION:" + response.path("taskRef").asText());
          answer.putArray("limitations").add("Simulated opinion; no business correctness or adoption");
        });
        Files.write(Path.of(arguments[1]), CODEC.encodeCanonical(response).copyToByteArray());
        return;
      }
      OntologyUseKind kind = OntologyUseKind.valueOf(schema.at("/properties/kind/const").asText());
      if (!OntologyUseWireContract.readingDrivenSchemaId(kind).equals(schema.path("$id").asText()))
        throw new IllegalArgumentException("simulation accepts only the exact ordinary task schema");
      String prompt = Files.readString(Path.of(arguments[2]));
      String marker = "结构化输入：\n";
      JsonNode input = JSON.readTree(prompt.substring(prompt.indexOf(marker) + marker.length(),
          prompt.lastIndexOf("\n\n只返回与提供 JSON Schema")));
      ObjectNode raw = JSON.createObjectNode().put("taskRef", schema.at("/properties/taskRef/const").asText())
          .put("kind", kind.name());
      raw.putArray("unknowns");
      ObjectNode scope = raw.putObject("scopeAssessment");
      scope.set("readUseRefs", input.path("task").path("useRefs").deepCopy());
      scope.putArray("unresolvedScope"); scope.putArray("limitations");
      if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING)
        raw.set("kindVariant", input.path("task").path("kindVariant").deepCopy());
      if (kind == OntologyUseKind.BUSINESS_BINDING) {
        ObjectNode results = raw.putObject("bindingResults");
        input.path("availableBindings").fields().forEachRemaining(entry -> {
          ObjectNode binding = results.putObject(entry.getKey());
          binding.set("bindingRef", entry.getValue().path("relationRef").deepCopy());
          ontology(binding.putObject("ontology"));
        });
      } else {
        ObjectNode ontology = raw.putObject("ontology"); ontology(ontology);
        if (kind == OntologyUseKind.LOCAL) record(ontology, "entities", "simulated model entity");
        if (kind == OntologyUseKind.REFERENCE && !"1".equals(System.getenv("SOURCEANALYSIS_SCRIPTED_EMPTY_REFERENCE"))) for (int index = 0; index < 2; index++) {
          ObjectNode relation = record(ontology, "relations", "simulated relation " + index);
          relation.putNull("fromEntityRef"); relation.putNull("toEntityRef");
        }
      }
      Files.write(Path.of(arguments[1]), CODEC.encodeCanonical(raw).copyToByteArray());
    }

    private static void ontology(ObjectNode ontology) { CATEGORIES.forEach(ontology::putArray); }
    private static ObjectNode record(ObjectNode ontology, String category, String name) {
      ObjectNode record = ontology.withArray(category).addObject().put("businessName", name)
          .put("meaning", "simulated opinion; no business correctness claim");
      for (String field : List.of("relatedRefs", "conditions", "evidence", "limitations", "details")) record.putArray(field);
      return record;
    }
  }
}
