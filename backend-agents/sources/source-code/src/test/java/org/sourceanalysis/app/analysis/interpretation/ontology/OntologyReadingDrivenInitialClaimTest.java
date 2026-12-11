package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
import org.sourceanalysis.app.analysis.knowledge.OntologySecondReadingScopePlanner;
import org.sourceanalysis.app.analysis.knowledge.OntologySelectedCanonicalOutcomeReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Fresh consumer boundary: real first-layer capture and canonical directory, no current-review frame. */
class OntologyReadingDrivenInitialClaimTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String CONTRACT = "ontology-reading-driven-claim-review";
  private static final List<String> CATEGORIES = List.of("entities", "identities", "properties", "relations", "actions",
      "rules", "processes", "dimensions", "measures", "metrics");
  @TempDir Path root;

  @Test void firstLayerCapturePreparesBlindClaimGoalsWithoutPriorNativeReview() throws Exception {
    withSource(source -> {
      ArrayNode goals = prepare(source);
      assertThat(goals).hasSize(1);
      assertThat(goals.at("/0/initialStage").asText()).isEqualTo("READ");
      assertThat(goals.at("/0/stableIdentity").isNull()).isTrue();
      assertThat(goals.at("/0/input/records/0/value")).isEqualTo(source.saved().at("/response/ontology/metrics/0"));
      assertThat(goals.at("/0/input/evidenceMaterial")).isEqualTo(source.prepared().packet().input());
      assertThat(goals.toString()).doesNotContain("recordReview", "knownIssueDispositions", "nativeRepairPolicy", "priorNativeReview");
      assertThat(source.handoff().currentView().at("/effectiveCatalog/records/0/details/0/value").asText())
          .isEqualTo("DIVIDE(one operand); unknown business meaning");
      ObjectNode noQuestions = source.menu().deepCopy(); noQuestions.putArray("questions");
      assertThat(prepare(source, source.saved(), noQuestions)).isEmpty();
      ObjectNode drift = source.saved().deepCopy();
      ((ObjectNode) drift.at("/preparedSnapshot/sourceMap")).put("drift", true);
      assertThatThrownBy(() -> prepare(source, drift)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    });
  }

  @Test void allRecordsPrepareDistinctOwnerGoalsFromTheActualScopeDirectory() throws Exception {
    withSource(false, true, source -> {
      int beforeCalls = source.calls().get();
      Method prepare;
      try {
        prepare = OntologyReviewedComposition.class.getMethod("prepareAllReadingDrivenClaimReviewGoals",
            OntologyNativeReadingHandoff.VerifiedNativeHandoff.class, ObjectNode.class, Map.class, ObjectNode.class);
      } catch (NoSuchMethodException missing) {
        throw new AssertionError("All ordinary records must generate task-local review goals without a handwritten menu", missing);
      }
      ObjectNode model = J.objectNode().put("model", "luna").put("reasoningEffort", "low")
          .put("serviceTier", "default").put("fastMode", false);
      ArrayNode goals = (ArrayNode) prepare.invoke(null, source.handoff(), source.scopes(), source.savedMaterials(), model);
      assertThat(source.savedMaterials()).hasSize(2);
      assertThat(goals).hasSize(2);
      Set<String> expected = new java.util.TreeSet<>(), supplied = new java.util.TreeSet<>(), identities = new java.util.TreeSet<>();
      for (JsonNode record : source.handoff().directory().path("records")) expected.add(record.path("recordRef").asText());
      for (JsonNode goal : goals) {
        assertThat(identities.add(goal.path("scopeRef").asText())).isTrue();
        assertThat(goal.path("initialStage").asText()).isEqualTo("READ");
        assertThat(goal.at("/sourceMap/nativeMemberReviewContract").asText()).isEqualTo(CONTRACT);
        assertThat(goal.at("/sourceMap/ordinaryReviewScope").asText()).isEqualTo("ALL_MODEL_RECORDS");
        assertThat(goal.at("/input/questions")).hasSize(1);
        JsonNode question = goal.at("/input/questions/0");
        assertThat(question.path("questionKind").asText()).isEqualTo("MODEL_RECORD");
        assertThat(question.path("reviewedFields")).containsExactly(J.textNode("businessName"), J.textNode("meaning"),
            J.textNode("relatedRefs"), J.textNode("conditions"), J.textNode("evidence"), J.textNode("limitations"), J.textNode("details"));
        String owner = goal.at("/input/evidenceMaterial/task/taskRef").asText();
        assertThat(source.savedMaterials()).containsKey(owner);
        for (JsonNode target : question.path("targetRefs")) assertThat(supplied.add(target.asText())).isTrue();
        assertThat(goal.at("/input/records/0/value/details/0/value").asText())
            .isEqualTo("DIVIDE(one operand); unknown business meaning");
      }
      assertThat(supplied).isEqualTo(expected);
      assertThat(prepare.invoke(null, source.handoff(), source.scopes(), source.savedMaterials(), model)).isEqualTo(goals);
      assertThat(source.calls()).hasValue(beforeCalls);
      Map<String, ObjectNode> missing = new LinkedHashMap<>(source.savedMaterials()); missing.remove(missing.keySet().iterator().next());
      assertThatThrownBy(() -> prepare.invoke(null, source.handoff(), source.scopes(), missing, model))
          .hasRootCauseInstanceOf(IllegalArgumentException.class);
    });
  }

  @Test void projectedAllRecordReviewRequiresAndBindsTheRestoredAuthenticatedMaterial() throws Exception {
    withSource(false, true, OntologyRequestFactory.SCOPED_READING_PROJECTION, false, source -> {
      Method prepare = OntologyReviewedComposition.class.getMethod("prepareAllReadingDrivenClaimReviewGoals",
          OntologyNativeReadingHandoff.VerifiedNativeHandoff.class, ObjectNode.class, Map.class, Map.class, ObjectNode.class);
      ObjectNode model = J.objectNode().put("model", "luna");
      assertThatThrownBy(() -> prepare.invoke(null, source.handoff(), source.scopes(), source.savedMaterials(), Map.of(), model))
          .hasRootCauseInstanceOf(IllegalArgumentException.class);
      ArrayNode goals = (ArrayNode) prepare.invoke(null, source.handoff(), source.scopes(), source.savedMaterials(), source.originalMaterials(), model);
      assertThat(goals).hasSize(2);
      for (JsonNode goal : goals) assertThat(goal.at("/input/evidenceMaterial"))
          .isEqualTo(source.originalMaterials().get(goal.at("/input/evidenceMaterial/task/taskRef").asText()));
      Map<String, ObjectNode> drift = new LinkedHashMap<>(source.originalMaterials());
      String owner = drift.keySet().iterator().next();
      drift.put(owner, drift.get(owner).deepCopy().put("unsupportedRestoration", true));
      assertThatThrownBy(() -> prepare.invoke(null, source.handoff(), source.scopes(), source.savedMaterials(), drift, model))
          .hasRootCauseInstanceOf(IllegalArgumentException.class);
    });
  }

  @Test void aKnownSourceBlockedOwnerDoesNotSuppressIndependentAllRecordGroups() throws Exception {
    withSource(false, true, OntologyRequestFactory.SCOPED_PROJECTION_V1, true, source -> {
      Method prepare = OntologyReviewedComposition.class.getMethod("prepareAllReadingDrivenClaimReviewGoals",
          OntologyNativeReadingHandoff.VerifiedNativeHandoff.class, ObjectNode.class, Map.class, ObjectNode.class);
      ArrayNode goals = (ArrayNode) prepare.invoke(null, source.handoff(), source.scopes(), source.savedMaterials(), J.objectNode().put("model", "luna"));
      assertThat(goals).hasSize(2);
      List<String> stages = new ArrayList<>(); Set<String> represented = new java.util.TreeSet<>();
      for (JsonNode goal : goals) {
        stages.add(goal.path("initialStage").asText());
        for (JsonNode question : goal.at("/input/questions"))
          for (JsonNode ref : question.path("targetRefs")) assertThat(represented.add(ref.asText())).isTrue();
        if (goal.path("initialStage").asText().equals("BLOCKED")) {
          assertThat(goal.path("blockReason").asText()).isEqualTo("READING_DRIVEN_SOURCE_UNAVAILABLE");
          assertThat(goal.at("/input/records/0/value/details/0/value").asText())
              .isEqualTo("DIVIDE(one operand); unknown business meaning");
        }
      }
      assertThat(stages).containsExactlyInAnyOrder("BLOCKED", "READ");
      assertThat(represented).hasSize(source.handoff().directory().path("records").size());
    });
  }

  @Test void authenticatedAllRecordSavedViewsKeepNativeAddressesForEverySupportedSourceRule() throws Exception {
    String mode = "saved-model-with-native-record-refs";
    for (String rule : List.of(OntologyRequestFactory.SCOPED_PROJECTION_V1,
        OntologyRequestFactory.SCOPED_READING_PROJECTION, OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION)) {
      withSource(false, true, rule, false, source -> {
        ObjectNode model = J.objectNode().put("model", "luna");
        ArrayNode oldGoals = OntologyReviewedComposition.prepareAllReadingDrivenClaimReviewGoals(source.handoff(), source.scopes(),
            source.savedMaterials(), source.originalMaterials(), model);
        ArrayNode goals = OntologyReviewedComposition.prepareAllReadingDrivenClaimReviewGoals(source.handoff(), source.scopes(),
            source.savedMaterials(), source.originalMaterials(), model, mode);
        assertThat(goals).hasSize(2);
        assertThat(goals).isNotEqualTo(oldGoals);
        for (JsonNode goal : goals) {
          assertThat(goal.at("/sourceMap/ordinaryInputRepresentation").asText()).isEqualTo(mode);
          assertThat(goal.at("/sourceMap/existingClaimAuthority/sourceProjectionRule").asText()).isEqualTo(rule);
          String owner = goal.at("/sourceMap/readingDrivenMaterialTaskRef").asText();
          ObjectNode saved = source.savedMaterials().get(owner);
          ObjectNode exactView = (ObjectNode) JSON.parseCanonical(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(
              java.util.Base64.getDecoder().decode(saved.at("/preparedSnapshot/request/untrustedInputBase64").asText())));
          assertThat(goal.at("/input/evidenceMaterial")).isEqualTo(exactView);
          assertThat(goal.at("/sourceMap/existingClaimAuthority/restoredMaterialSha256").asText())
              .isEqualTo(hash(source.originalMaterials().get(owner)));
          for (JsonNode row : goal.at("/input/records")) {
            assertThat(row.size()).isEqualTo(4);
            assertThat(row.at("/nativeRef/taskRef").asText()).isEqualTo(owner);
            assertThat(row.path("value")).isEqualTo(saved.path("response").at(row.at("/nativeRef/path").asText()));
          }
          var request = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.prepareScopedLive("READ",
              (ObjectNode) goal.path("input"), (ObjectNode) goal.path("sourceMap"));
          if (OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(rule))
            assertThat(request.request().systemInstructions()).doesNotContain("readingColumnShapes");
          else assertThat(request.request().systemInstructions()).contains("/evidenceMaterial", "本轮回答严格服从当前JSON Schema");
          if (OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION.equals(rule))
            assertThat(request.request().systemInstructions()).contains("referencePaths", "taskAddresses");
        }
        assertThat(OntologyReviewedComposition.prepareAllReadingDrivenClaimReviewGoals(source.handoff(), source.scopes(),
            source.savedMaterials(), source.originalMaterials(), model)).isEqualTo(oldGoals);
        Map<String, ObjectNode> drift = new LinkedHashMap<>(source.originalMaterials());
        String owner = drift.keySet().iterator().next();
        drift.put(owner, drift.get(owner).deepCopy().put("drift", true));
        assertThatThrownBy(() -> OntologyReviewedComposition.prepareAllReadingDrivenClaimReviewGoals(source.handoff(), source.scopes(),
            source.savedMaterials(), drift, model, mode)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OntologyReviewedComposition.prepareAllReadingDrivenClaimReviewGoals(source.handoff(), source.scopes(),
            source.savedMaterials(), source.originalMaterials(), model, "unknown")).isInstanceOf(IllegalArgumentException.class);
      });
    }
  }

  @Test void readonlyPublicationStateDoesNotRequireEffectiveBusinessMembership() throws Exception {
    withSource(source -> {
      ObjectNode report = J.objectNode().put("unknownStarts", 0).put("modelStarts", 2).put("newModelStarts", 2).put("startAttempts", 2);
      report.putArray("dispositions").addObject().put("scopeRef", source.menu().path("scopeRef").asText()).put("state", "CHECKED");
      report.putArray("tasks"); report.putArray("sessions"); report.putArray("supplements");
      ObjectNode binding = J.objectNode().put("existingClaimReviewContract", CONTRACT).put("evidenceRunId", source.run().value());
      binding.putArray("existingClaimReviews").addObject().put("adoption", "NOT_APPLIED").put("pairState", "AGREED");
      ObjectNode view = source.handoff().currentView();
      var constructor = OntologyReviewedComposition.VerifiedNativeReviews.class.getDeclaredConstructor(
          OntologyNativeReadingHandoff.VerifiedNativeHandoff.class, ObjectNode.class, ObjectNode.class, ObjectNode.class,
          ObjectNode.class, OntologyRunOutput.class, OntologyNativeReadingHandoff.VerifiedTaskGraph.class, String.class, List.class);
      constructor.setAccessible(true);
      var verified = (OntologyReviewedComposition.VerifiedNativeReviews) constructor.newInstance(source.handoff(), view,
          source.scopes(), report, binding, source.original(), null, "a".repeat(64), List.of(source.recordRef()));
      assertThat(verified.derivedView()).isEqualTo(view);
      assertThat(verified.executionState().path("requiredScopeComplete").asBoolean()).isTrue();
      assertThat(verified.executionState().path("semanticReviewState").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
      var privateInput = new ArtifactReference(ArtifactId.parse("model-job-execution-config:" + "e".repeat(64)), new Sha256Digest("e".repeat(64)));
      var documents = OntologyReviewedComposition.documentsNativeFirstReadingReviews(source.run(), verified, privateInput);
      assertThat(documents.get("ontology-catalog.json").path("derivedView")).isEqualTo(view);
      assertThat(documents.get("ontology-coverage.json").at("/execution/businessAdoptions").asInt(-1)).isZero();
      assertThat(documents.get("ontology-coverage.json").at("/execution/stage").asText()).isEqualTo("READ_BLIND_CHECK_EXISTING_CLAIMS");
      assertThat(documents.get("ontology-coverage.json").at("/modelRecords/count").asInt(-1)).isEqualTo(1);
      assertThat(documents.get("ontology-coverage.json").at("/modelRecords/adoption").asText()).isEqualTo("NOT_APPLIED");
      assertThat(documents.get("ontology-coverage.json").has("membership")).isFalse();
    });
  }

  @Test void validEmptyFirstLayerStopsBeforeCreatingSecondReadingWork() throws Exception {
    withSource(true, source -> {
      assertThat(source.saved().path("status").asText()).isEqualTo("SUCCEEDED");
      assertThat(source.handoff().directory().path("records")).isEmpty();
      for (String category : CATEGORIES) assertThat(source.saved().at("/response/ontology/" + category)).isEmpty();
      var beforeFiles = files(root);
      int beforeCalls = source.calls().get();
      ObjectNode plan = J.objectNode().put("nativeMemberReviewContract", CONTRACT);
      Method guard;
      try {
        guard = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime")
            .getDeclaredMethod("requireReadingDrivenReviewRecords", JsonNode.class, ObjectNode.class);
      } catch (NoSuchMethodException missing) {
        throw new AssertionError("A valid empty ordinary answer must stop before creating second-reading work", missing);
      }
      guard.setAccessible(true);
      assertThatThrownBy(() -> guard.invoke(null, plan, source.handoff().directory()))
          .hasRootCauseMessage("ONTOLOGY_READING_DRIVEN_NO_RECORDS_TO_REVIEW");
      ObjectNode historical = plan.deepCopy().put("nativeMemberReviewContract", "existing-claims-with-program-located-evidence");
      guard.invoke(null, historical, source.handoff().directory());
      assertThat(source.calls()).hasValue(beforeCalls);
      assertThat(files(root)).isEqualTo(beforeFiles);
      assertThat(source.saved().path("status").asText()).isEqualTo("SUCCEEDED");
    });
  }

  private ArrayNode prepare(Source source) throws Exception { return prepare(source, source.saved()); }

  private ArrayNode prepare(Source source, ObjectNode saved) throws Exception {
    return prepare(source, saved, source.menu());
  }

  private ArrayNode prepare(Source source, ObjectNode saved, ObjectNode menu) throws Exception {
    Method method;
    try {
      method = OntologyReviewedComposition.class.getMethod("prepareReadingDrivenClaimReviewGoals",
          OntologyNativeReadingHandoff.VerifiedNativeHandoff.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("Fresh ordinary claims must use the first-layer capture without a current correction frame", missing);
    }
    return (ArrayNode) method.invoke(null, source.handoff(), source.scopes(), menu, saved,
        J.objectNode().put("model", "luna").put("reasoningEffort", "low").put("serviceTier", "default").put("fastMode", false));
  }

  private void withSource(CheckedConsumer action) throws Exception { withSource(false, action); }

  private void withSource(boolean empty, CheckedConsumer action) throws Exception { withSource(empty, false, action); }

  private void withSource(boolean empty, boolean allOwners, CheckedConsumer action) throws Exception {
    withSource(empty, allOwners, OntologyRequestFactory.SCOPED_PROJECTION_V1, false, action);
  }

  private void withSource(boolean empty, boolean allOwners, String projectionRule, boolean sourceBlocked, CheckedConsumer action) throws Exception {
    var fixture = allOwners ? actualTwoOwnerFixture()
        : OntologyUseMaterialPreparationTest.p06ActualProjectionFixture(OntologyUseMaterialPreparationTest.actualProjectionPageText());
    var support = fixture.corpus().sourceSupport().orElseThrow();
    var policies = OntologyP09StorageFixture.policiesWithScopedStep06V4();
    var controls = OntologyP09StorageFixture.controls(policies);
    Path journalRoot = Files.createTempDirectory(root, "journal-");
    var run = AnalysisRunId.parse("analysis-run:" + "d".repeat(64));
    try (var handle = RunStoreBootstrap.openForTest(Files.createTempDirectory(root, "store-"))) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      var evidence = OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies, support.basis());
      var manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
      var selection = OntologyTaskPlanner.selectFrontendUses(fixture.materials(), manifest, fixture.corpus().entries().keySet());
      assertThat(selection.hasBlockingGaps()).isFalse();
      var finalRefs = List.copyOf(selection.taskRefs());
      if (allOwners) {
        List<UseTaskManifest.Task> locals = finalRefs.stream().map(manifest::task)
            .filter(task -> task.kind() == OntologyUseKind.LOCAL).toList();
        assertThat(locals).as("the actual producer must supply two distinct task owners before publishing").hasSize(2);
        assertThat(locals.stream().flatMap(task -> task.entryIds().stream()).collect(java.util.stream.Collectors.toSet()))
            .containsExactlyInAnyOrder("ordinary-source-one", "ordinary-source-two");
      }
      ArrayNode finalArray = J.arrayNode(); finalRefs.forEach(finalArray::add);
      var profile = OntologyUseTaskPlannerTest.profile();
      var factory = new OntologyRequestFactory(projectionRule, "ontology-reading-driven-basic-validation");
      Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
      for (String task : finalRefs) if (manifest.task(task).kind() == OntologyUseKind.LOCAL)
        prepared.put(task, factory.prepareScopedLocalUse(manifest, task, fixture.corpus(), fixture.materials(), profile,
            OntologyUsePersistenceP09Test.actualIdentity(), hash(selection.receipt()), hash(finalArray), null,
            "urn:sourceanalysis:ontology-local-reading-driven-response"));
      var provider = new SourceProvider(prepared, empty);
      var results = new OntologyTaskExecutor(OntologyUsePersistenceP09Test.config(journalRoot, provider, run, profile))
          .executeUses(new ArrayList<>(prepared.values()), "ontologySingleEntry");
      assertThat(results.outcomes()).allSatisfy(outcome -> assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
      ModulePublicationReference checkpoint = new OntologyCheckpointPublisher(modules,
          projectionRule, "ontology-reading-driven-basic-validation").publishScopedLocal(run, controls,
          evidence.stepReference(), support.basis(), manifest, fixture.materials(), results, selection, List.of(), finalRefs,
          null, profile, prepared);
      var actual = results.outcomes().get(0);
      Set<String> selectedTasks = allOwners ? Set.copyOf(prepared.keySet()) : Set.of(actual.taskRef());
      var selected = OntologySelectedCanonicalOutcomeReader.open(modules, checkpoint, selectedTasks,
          fixture.corpus().sourceKey(), hash(selection.receipt()));
      ObjectNode directory = OntologyNativeReadingHandoff.combineIssueGuidedRecords(List.of(selected));
      assertThat(directory.path("records")).hasSize(empty ? 0 : selectedTasks.size());
      var journal = new PrivateModelJobResultStore(journalRoot, run, "ontology-single-entry");
      ObjectNode raw = OntologyNativeReadingHandoff.matchNativeRawCaptures(selected, journal);
      ObjectNode captured = OntologyNativeReadingHandoff.matchSavedPreparedOutcomes(selected, journal);
      assertThat(raw.path("matched")).hasSize(selectedTasks.size()); assertThat(captured.path("matched")).hasSize(selectedTasks.size());
      ObjectNode packet = OntologyNativeReadingHandoff.compileReadingSources(selected, support.basis(), support.sources());
      assertThat(packet.path("codeUnits")).isNotEmpty();
      String checkpointKey = "native-checkpoint:" + hash(OntologyPublicationSupport.metadataNode(checkpoint));
      ObjectNode provenance = J.objectNode().put("directorySha256", hash(directory)).put("sourcePacketSha256", hash(packet));
      provenance.putObject("captureReceipts").putObject(checkpointKey).putObject("chunk").set("prepared", captured);
      ObjectNode authentication = provenance.putObject("taskAuthentication");
      selectedTasks.forEach(task -> authentication.putObject(task).put("readable", true));
      if (sourceBlocked) ((ObjectNode) authentication.path(selectedTasks.stream().sorted().findFirst().orElseThrow())).put("readable", false);
      // The source-issuer's outer filesystem reader is tested separately; this fixture supplies only its actual bounded values.
      var constructor = OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructor(SelectedSourceBasis.class,
          ObjectNode.class, ObjectNode.class, ObjectNode.class, List.class, Path.class);
      constructor.setAccessible(true);
      var handoff = (OntologyNativeReadingHandoff.VerifiedNativeHandoff) constructor.newInstance(support.basis(), directory,
          packet, provenance, List.of(), journalRoot);
      String ref = empty ? null : directory.at("/records/0/recordRef").asText();
      var graph = OntologyNativeReadingHandoff.authenticateTaskGraph(modules, checkpoint, fixture.corpus().sourceKey());
      ObjectNode allScopes = OntologySecondReadingScopePlanner.plan(handoff, graph);
      ObjectNode scopes = empty || allOwners ? allScopes : OntologyReviewedComposition.selectExactMemberReviewScopes(allScopes, List.of(ref));
      ObjectNode menu = J.objectNode().put("schemaVersion", CONTRACT + "-questions").put("materialTaskRef", actual.taskRef())
          .put("scopeRef", empty ? "scope:empty" : scopes.at("/scopes/0/scopeRef").asText());
      ArrayNode questions = menu.putArray("questions");
      if (!empty) {
        ObjectNode question = questions.addObject().put("questionKind", "MODEL_RECORD");
        question.putArray("targetRefs").add(ref); question.putArray("reviewedFields").add("meaning").add("details");
        question.putArray("operationRefs"); question.putArray("sourceObservationRefs");
      }
      var original = new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE, checkpoint, null,
          evidence.stepReference(), support.basis(), manifest.canonicalSha256(), true, true, true, "CANDIDATE_UNREVIEWED");
      Map<String, ObjectNode> savedMaterials = new LinkedHashMap<>();
      for (var outcome : results.outcomes()) if (selectedTasks.contains(outcome.taskRef())) savedMaterials.put(outcome.taskRef(), outcome.toJson());
      Map<String, ObjectNode> originalMaterials = new LinkedHashMap<>();
      selectedTasks.forEach(task -> originalMaterials.put(task, prepared.get(task).packet().input()));
      action.accept(new Source(handoff, scopes, menu, actual.toJson(), prepared.get(actual.taskRef()), run, ref, original,
          provider.calls, savedMaterials, originalMaterials));
    }
  }

  /** The existing p06 two-entry producer pattern, retaining each page's actual arguments. */
  private static OntologyUseTaskPlannerTest.Fixture actualTwoOwnerFixture() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    var support = OntologyUseMaterialPreparationTest.actualProjectionSourceSupport(page);
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    String pageSha = OntologyPublicationSupport.sha256Hex(page.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    for (String entryId : List.of("ordinary-source-one", "ordinary-source-two")) {
      ObjectNode entry = OntologyUseMaterialPreparationTest.actualProjectionEntry(entryId, page, pageSha);
      entry.put("sourceKey", sourceKey); entries.put(entryId, entry);
    }
    var corpus = new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    var materials = OntologyUseMaterialPreparationTest.actualProjectionProjector().prepareUses(corpus);
    return new OntologyUseTaskPlannerTest.Fixture(corpus, materials,
        OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static final class SourceProvider implements StructuredModelProvider {
    private final Map<String, PreparedOntologyUseRequest> requests;
    private final boolean empty;
    private final AtomicInteger calls = new AtomicInteger();
    SourceProvider(Map<String, PreparedOntologyUseRequest> requests, boolean empty) { this.requests = Map.copyOf(requests); this.empty = empty; }
    public StructuredModelResponse generate(StructuredModelRequest request) { return generate(request, ignored -> {}); }
    public StructuredModelResponse generate(StructuredModelRequest request, Consumer<StructuredModelRawCapture> observer) {
      assertThat(requests.get(request.taskId()).request()).isEqualTo(request);
      calls.incrementAndGet();
      ObjectNode response = J.objectNode().put("taskRef", request.taskId()).put("kind", "LOCAL");
      response.putArray("unknowns");
      ObjectNode assessment = response.putObject("scopeAssessment");
      assessment.putArray("readUseRefs"); assessment.putArray("unresolvedScope"); assessment.putArray("limitations");
      ObjectNode ontology = response.putObject("ontology"); CATEGORIES.forEach(ontology::putArray);
      if (!empty) {
        ObjectNode metric = ontology.withArray("metrics").addObject().put("businessName", "Unreviewed metric").put("meaning", "Unknown");
        for (String name : List.of("relatedRefs", "conditions", "evidence", "limitations", "details")) metric.putArray(name);
        metric.withArray("details").addObject().put("name", "formula").put("value", "DIVIDE(one operand); unknown business meaning").putArray("relatedRefs");
      }
      var raw = JSON.encodeCanonical(response); observer.accept(StructuredModelRawCapture.fromActual(raw));
      return new StructuredModelResponse(raw, new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only"));
    }
  }

  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
  private static Set<String> files(Path root) throws Exception {
    try (var paths = Files.walk(root)) {
      return paths.filter(Files::isRegularFile).map(root::relativize).map(Path::toString).collect(java.util.stream.Collectors.toSet());
    }
  }
  private record Source(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes, ObjectNode menu,
      ObjectNode saved, PreparedOntologyUseRequest prepared, AnalysisRunId run, String recordRef, OntologyRunOutput original,
      AtomicInteger calls, Map<String, ObjectNode> savedMaterials, Map<String, ObjectNode> originalMaterials) {}
  private interface CheckedConsumer { void accept(Source source) throws Exception; }
}
