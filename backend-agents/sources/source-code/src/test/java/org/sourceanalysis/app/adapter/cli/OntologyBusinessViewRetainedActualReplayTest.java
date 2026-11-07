package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;

/** Explicit local replay of the retained H/E recipe; never part of the ordinary test run. */
class OntologyBusinessViewRetainedActualReplayTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String ENABLE_PROPERTY = "businessView.retainedActualReplay";
  private static final String CONFIG_PROPERTY = ENABLE_PROPERTY + ".config";
  private static final String PLAN_PROPERTY = ENABLE_PROPERTY + ".plan";
  private static final String EXISTING_RUN_PROPERTY = ENABLE_PROPERTY + ".existingRun";
  private static final String RUN_ID_LINE = "(?m)^runId=(analysis-run:[a-f0-9]+)$";

  @Test
  @EnabledIfSystemProperty(named = ENABLE_PROPERTY, matches = "true")
  void replaysOnlyTheRetainedReviewPlanAndChecksTheActualDerivedCounts() throws Exception {
    Path configPath = requiredInputPath(CONFIG_PROPERTY);
    Path planPath = requiredInputPath(PLAN_PROPERTY);
    JsonNode plan = JSON.readTree(Files.readAllBytes(planPath));
    assertThat(plan.path("schemaVersion").asText()).isEqualTo("ontology-refinement-plan-v5");
    assertThat(plan.path("tasks")).isEmpty();

    Path recipePath =
        Path.of(plan.path("businessViewRecipe").path("path").asText()).toAbsolutePath().normalize();
    Path moduleRoot = Path.of("").toAbsolutePath().normalize();
    byte[] recipeBytes = Files.readAllBytes(recipePath);
    assertThat(sha256(recipeBytes))
        .isEqualTo(plan.path("businessViewRecipe").path("sha256").asText());
    JsonNode recipe = JSON.readTree(recipeBytes);
    assertThat(recipe.path("profile").asText()).isEqualTo("RETAINED_REVIEWED_VIEW");
    assertThat(recipe.path("recordEvidence")).hasSize(1217);
    assertExplicitAuxiliaryEvidence(moduleRoot, recipe);
    assertHOriginalIsTheReplayInput(moduleRoot, plan, recipe);

    String existingRun = System.getProperty(EXISTING_RUN_PROPERTY);
    String runId;
    if (existingRun != null && !existingRun.isBlank()) {
      runId = AnalysisRunId.parse(existingRun.trim()).value();
      Invocation inspected = invoke(configPath, "inspect", List.of("--run", runId));
      assertThat(inspected.exitCode()).as(inspected.errors()).isZero();
      assertThat(inspected.output()).contains("lifecycleState=FINISHED");
    } else {
      Invocation started =
          invoke(
              configPath,
              "start",
              List.of("--target", "ontology-refinement", "--refinement-plan", planPath.toString()));
      assertThat(started.exitCode()).as(started.errors()).isZero();
      assertThat(started.output()).contains("lifecycleState=QUEUED");
      runId = runId(started.output());

      Invocation completed =
          invoke(
              configPath,
              "execute-step",
              List.of(
                  "--target",
                  "ontology-refinement",
                  "--run",
                  runId,
                  "--refinement-plan",
                  planPath.toString()));
      assertThat(completed.exitCode()).as(completed.errors()).isZero();
      assertThat(completed.output()).contains("lifecycleState=FINISHED");
    }
    assertNoModelJobsWereStarted(configPath, runId);

    Invocation catalogRead =
        artifact(configPath, runId, BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
    assertThat(catalogRead.exitCode()).as(catalogRead.errors()).isZero();
    JsonNode catalog = JSON.readTree(catalogRead.output());
    JsonNode publicView = catalog.path("derivedView");
    assertThat(publicView.path("schemaVersion").asText()).isEqualTo("ontology-derived-view-v1");
    ObjectNode view = reopenPrivateDerivedView(configPath, runId);
    assertThat(view.path("schemaVersion").asText()).isEqualTo("ontology-derived-view-v1");
    assertAgainstEComparisonArtifacts(moduleRoot, recipe, view);
    assertPublicCatalogMatchesExpectedView(publicView, view);
    assertRetainedEvidenceMembers(moduleRoot, recipe, view);
    assertAllOriginalRecordsRemainInPrivateEvidence(
        readReference(moduleRoot, recipe.path("priorView")), view.path("memberEvidence"));
    assertThat(view.path("aliases").findValuesAsText("kind")).contains("properties");
    assertThat(view.path("dispositions").findValuesAsText("status")).contains("APPLIED");
    assertThat(view.at("/effectiveCatalog/records").findValuesAsText("id")).doesNotContain("p258");
    boolean retainedP258 = false;
    for (JsonNode member : view.path("memberEvidence")) {
      if ("p258".equals(member.path("id").asText())
          || "p258".equals(member.path("originalRecord").path("id").asText())) {
        retainedP258 = true;
      }
    }
    assertThat(retainedP258)
        .as("the isolated record remains available in private lineage")
        .isTrue();
    JsonNode isolation =
        readReference(moduleRoot, recipe.path("retainedEvidence").path("recordDispositions"));
    for (JsonNode isolated : isolation.path("records")) {
      boolean exactPrivateRecord = false;
      for (JsonNode member : view.path("memberEvidence")) {
        if (isolated.equals(member.path("originalRecord"))) exactPrivateRecord = true;
      }
      assertThat(exactPrivateRecord)
          .as(
              "isolated member %s remains unchanged in private lineage",
              isolated.path("id").asText())
          .isTrue();
    }
    assertAppliedTypeViewDecision(moduleRoot, recipe, view);
    JsonNode priorPayload = readReference(moduleRoot, recipe.path("priorPayload"));
    List<String> isolatedMeanings = new ArrayList<>();
    for (JsonNode reviewReference : recipe.path("retainedEvidence").path("meaningDispositions")) {
      JsonNode decision = readReference(moduleRoot, reviewReference);
      String pointer = decision.path("rawPointer").asText();
      String parentPointer = pointer.substring(0, pointer.lastIndexOf('/'));
      JsonNode original = priorPayload.at(parentPointer);
      JsonNode current = view.at("/presentationData" + parentPointer.substring("/data".length()));
      assertThat(original.path("meaning").asText()).isEqualTo(decision.path("before").asText());
      assertThat(current.path("meaning").isNull()).isTrue();
      assertThat(current.path("formula")).isEqualTo(original.path("formula"));
      for (String state :
          List.of("candidateState", "adoptionState", "formalState", "sourceReviewState")) {
        assertThat(current.path(state)).isEqualTo(original.path(state));
      }
      isolatedMeanings.add(decision.path("before").asText());
    }

    assertThat(catalogRead.output())
        .contains("FINITE_SOURCE_REVIEW")
        .doesNotContain(
            ".workspace/",
            "rawRecord",
            "reviewRecord",
            "APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE");

    Invocation markdownRead =
        artifact(configPath, runId, BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN);
    assertThat(markdownRead.exitCode()).as(markdownRead.errors()).isZero();
    assertThat(markdownRead.output())
        .startsWith("# 业务本体全景")
        .contains("FINITE_SOURCE_REVIEW", recipe.path("sourceBasis").path("snapshotId").asText())
        .doesNotContain(
            "/Users/yexiaoguang",
            ".workspace/",
            "retained-review-recipe.json",
            "rawRecord",
            "reviewRecord");
    for (String originalMeaning : isolatedMeanings) {
      assertThat(catalogRead.output()).doesNotContain(originalMeaning);
      assertThat(markdownRead.output()).doesNotContain(originalMeaning);
    }
    assertThat(catalog.path("sourceBasis").at("/preparedSource/sourceVersionId").asText())
        .isEqualTo(recipe.path("sourceBasis").at("/preparedSource/sourceVersionId").asText());
  }

  private static ObjectNode reopenPrivateDerivedView(Path configPath, String runId)
      throws Exception {
    Class<?> runtime = OntologyConfiguredRuntime.class;
    Class<?> configurationType = nestedType(runtime, "Configuration");
    Class<?> storesType = nestedType(runtime, "OpenedStores");
    Object configuration =
        invoke(configurationType.getDeclaredMethod("load", Path.class), null, configPath);
    Object stores =
        invoke(storesType.getDeclaredMethod("open", configurationType), null, configuration);
    try {
      Object store = invoke(storesType.getDeclaredMethod("store"), stores);
      AnalysisRunOutput savedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(
                  (org.sourceanalysis.app.artifact.RunStoreHandle) store,
                  AnalysisRunId.parse(runId))
              .orElseThrow(() -> new AssertionError("completed run output is missing"));
      var ontology = savedOutput.ontologyOutput();
      assertThat(ontology).isNotNull();
      assertThat(ontology.catalogCheckpoint()).isNotNull();

      CanonicalModuleArtifactStore outputModules =
          (CanonicalModuleArtifactStore)
              invoke(storesType.getDeclaredMethod("outputModules"), stores);
      CanonicalAnalysisStepArtifactStore steps =
          (CanonicalAnalysisStepArtifactStore)
              invoke(storesType.getDeclaredMethod("evidenceSteps"), stores);
      CanonicalModuleArtifactStore baseModules =
          (CanonicalModuleArtifactStore)
              invoke(
                  runtime.getDeclaredMethod(
                      "refinementBaseModulesForArtifact",
                      configurationType,
                      storesType,
                      AnalysisRunId.class),
                  null,
                  configuration,
                  stores,
                  AnalysisRunId.parse(runId));
      return new OntologyArtifactReader(outputModules, steps, baseModules)
          .reopenBusinessView(ontology.catalogCheckpoint());
    } finally {
      invoke(storesType.getDeclaredMethod("close"), stores);
    }
  }

  private static Class<?> nestedType(Class<?> owner, String simpleName) {
    for (Class<?> nested : owner.getDeclaredClasses()) {
      if (nested.getSimpleName().equals(simpleName)) return nested;
    }
    throw new AssertionError("missing configured runtime type " + simpleName);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    method.setAccessible(true);
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw failure;
    }
  }

  private static void assertPublicCatalogMatchesExpectedView(
      JsonNode publicView, JsonNode privateView) {
    JsonNode publicCatalog = publicView.path("effectiveCatalog");
    JsonNode privateCatalog = privateView.path("effectiveCatalog");
    for (String field : List.of("objects", "relations", "records", "scopes", "scenarios")) {
      assertThat(rowIds(publicCatalog.path(field)))
          .as("public retained catalog preserves ordered %s identities", field)
          .containsExactlyElementsOf(rowIds(privateCatalog.path(field)));
    }
    assertThat(publicCatalog.at("/overviewGraph/nodeRefs"))
        .isEqualTo(privateCatalog.at("/overviewGraph/nodeRefs"));
    assertGraphEdgesById(
        privateCatalog.at("/overviewGraph/edges"),
        publicCatalog.at("/overviewGraph/edges"),
        "overview");
    assertGraphViewsById(
        privateCatalog.path("scopes"), publicCatalog.path("scopes"), "public scope");
    assertGraphViewsById(
        privateCatalog.path("scenarios"), publicCatalog.path("scenarios"), "public scenario");
  }

  private static List<String> rowIds(JsonNode rows) {
    List<String> result = new ArrayList<>();
    for (JsonNode row : rows) result.add(row.path("id").asText());
    return result;
  }

  private static void assertGraphViewsById(JsonNode expected, JsonNode actual, String label) {
    assertThat(actual).hasSize(expected.size());
    for (JsonNode expectedEntry : expected) {
      String id = expectedEntry.path("id").asText();
      JsonNode actualEntry =
          StreamSupport.stream(actual.spliterator(), false)
              .filter(candidate -> id.equals(candidate.path("id").asText()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing " + label + " " + id));
      assertGraphEdgesById(
          expectedEntry.at("/view/graph/edges"),
          actualEntry.at("/view/graph/edges"),
          label + " " + id);
    }
  }

  private static void assertGraphEdgesById(JsonNode expected, JsonNode actual, String label) {
    assertThat(actual).as("%s graph edge count", label).hasSize(expected.size());
    for (JsonNode expectedEdge : expected) {
      String id = expectedEdge.path("id").asText();
      JsonNode actualEdge =
          StreamSupport.stream(actual.spliterator(), false)
              .filter(candidate -> id.equals(candidate.path("id").asText()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing " + label + " graph edge " + id));
      for (String field : List.of("recordRef", "from", "to", "path", "intermediateRefs")) {
        assertThat(actualEdge.path(field))
            .as("%s graph edge %s %s", label, id, field)
            .isEqualTo(expectedEdge.path(field));
      }
    }
  }

  private static void assertAllOriginalRecordsRemainInPrivateEvidence(
      JsonNode originalView, JsonNode memberEvidence) {
    Set<String> preserved = new HashSet<>();
    for (JsonNode evidence : memberEvidence) {
      JsonNode original = evidence.path("originalRecord");
      JsonNode raw = evidence.path("rawRecord");
      String kind =
          evidence.path("kind").asText(original.path("kind").asText(raw.path("kind").asText()));
      String id = evidence.path("id").asText(original.path("id").asText(raw.path("id").asText()));
      if (!kind.isBlank() && !id.isBlank()) preserved.add(kind + "\u0000" + id);
    }
    for (JsonNode row : originalView.path("records")) {
      assertThat(preserved)
          .as(
              "private lineage retains original %s/%s",
              row.path("kind").asText(), row.path("id").asText())
          .contains(row.path("kind").asText() + "\u0000" + row.path("id").asText());
    }
  }

  private static void assertRetainedEvidenceMembers(
      Path moduleRoot, JsonNode recipe, JsonNode derivedView) throws Exception {
    JsonNode run4 =
        readReference(
            moduleRoot, recipe.path("retainedEvidence").path("run4OriginalReviewedRecords"));
    JsonNode witnesses =
        readReference(moduleRoot, recipe.path("retainedEvidence").path("sourceWitnesses"));
    Map<String, JsonNode> evidenceByIdentity = new java.util.HashMap<>();
    for (JsonNode member : derivedView.path("memberEvidence")) {
      String identity = member.path("kind").asText() + "\u0000" + member.path("id").asText();
      if (member.path("rawRecord").isObject()) evidenceByIdentity.putIfAbsent(identity, member);
    }
    assertThat(recipe.path("recordEvidence")).hasSize(evidenceByIdentity.size());
    for (JsonNode entry : recipe.path("recordEvidence")) {
      String identity = entry.path("kind").asText() + "\u0000" + entry.path("id").asText();
      JsonNode member = evidenceByIdentity.get(identity);
      assertThat(member).as("verified member %s", identity).isNotNull();
      assertThat(member.path("rawRecord")).isEqualTo(run4.at(entry.path("run4Pointer").asText()));
      assertThat(member.path("facet")).isEqualTo(run4.at(entry.path("facetPointer").asText()));
      ObjectNode expectedProvenance =
          (ObjectNode) run4.path("provenanceByRef").path(entry.path("id").asText()).deepCopy();
      expectedProvenance.put("responseFingerprint", entry.path("response").path("sha256").asText());
      assertThat(member.path("provenance")).isEqualTo(expectedProvenance);
      assertThat(member.path("sourceBasis")).isEqualTo(witnesses.path("sourceBasis"));
      List<String> expectedWitnessKeys = new ArrayList<>();
      entry.path("witnessKeys").forEach(key -> expectedWitnessKeys.add(key.asText()));
      List<String> actualWitnessKeys = new ArrayList<>();
      member
          .path("witnesses")
          .forEach(witness -> actualWitnessKeys.add(witness.path("key").asText()));
      assertThat(actualWitnessKeys).containsExactlyElementsOf(expectedWitnessKeys);
    }
  }

  private static Path requiredInputPath(String property) throws Exception {
    String value = System.getProperty(property);
    assertThat(value).as("explicit opt-in path property %s", property).isNotBlank();
    return Path.of(value).toRealPath();
  }

  private static Invocation invoke(Path config, String operation, List<String> options) {
    StringWriter output = new StringWriter();
    StringWriter errors = new StringWriter();
    int exitCode =
        OntologyConfiguredRuntime.execute(
            config,
            operation,
            options,
            new PrintWriter(output, true),
            new PrintWriter(errors, true));
    return new Invocation(exitCode, output.toString(), errors.toString());
  }

  private static Invocation artifact(Path config, String runId, BusinessOutputArtifactKey key) {
    return invoke(
        config,
        "artifact",
        List.of("--run", runId, "--key", key.name(), "--max-bytes", "160000000"));
  }

  private static JsonNode readReference(Path moduleRoot, JsonNode reference) throws Exception {
    Path path = Path.of(reference.path("path").asText());
    if (!path.isAbsolute()) path = moduleRoot.resolve(path);
    byte[] bytes = Files.readAllBytes(path.normalize());
    assertThat(sha256(bytes)).isEqualTo(reference.path("sha256").asText());
    JsonNode document = JSON.readTree(bytes);
    String pointer = reference.path("pointer").asText("");
    return pointer.isBlank() ? document : document.at(pointer);
  }

  private static void assertAppliedTypeViewDecision(
      Path moduleRoot, JsonNode recipe, JsonNode derivedView) throws Exception {
    JsonNode refs = recipe.path("retainedEvidence").path("typeViewDecisions");
    JsonNode decision = readReference(moduleRoot, refs.path("reviewed-type-view-decision.json"));
    JsonNode original = readReference(moduleRoot, refs.path("original-records.json"));
    JsonNode receipt = readReference(moduleRoot, refs.path("record-rebinding-receipt.json"));

    assertThat(decision.path("decision").asText()).isEqualTo("GROUP_TYPE_VIEWS_ONLY");
    assertThat(decision.path("canonicalKey").asText()).isNotBlank();
    assertThat(decision.path("members")).hasSize(2);
    assertThat(original.path("objects")).hasSize(4);
    assertThat(receipt.path("originalObjectViews").asInt()).isEqualTo(4);
    assertThat(receipt.path("displayTypeViews").asInt()).isEqualTo(3);
    assertThat(receipt.path("allOriginalObjectFacetsRetained").asBoolean()).isTrue();
    assertThat(receipt.path("formalSameApplied").asBoolean()).isFalse();
    assertThat(receipt.path("canonicalPublicationModified").asBoolean()).isFalse();

    JsonNode typeViews = derivedView.at("/presentationData/typeViews");
    JsonNode canonical =
        StreamSupport.stream(typeViews.spliterator(), false)
            .filter(
                view ->
                    decision
                        .path("canonicalKey")
                        .asText()
                        .equals(view.path("id").asText(view.path("key").asText())))
            .findFirst()
            .orElseThrow(() -> new AssertionError("reviewed canonical type view is missing"));
    List<String> facetKeys =
        StreamSupport.stream(canonical.path("facets").spliterator(), false)
            .map(facet -> facet.path("key").asText())
            .toList();
    List<String> members =
        StreamSupport.stream(decision.path("members").spliterator(), false)
            .map(JsonNode::asText)
            .toList();
    assertThat(facetKeys).containsAll(members);
    assertThat(derivedView.path("dispositions").findValuesAsText("kind"))
        .contains("REVIEWED_TYPE_DISPLAY_GROUP");
  }

  private static void assertHOriginalIsTheReplayInput(
      Path moduleRoot, JsonNode plan, JsonNode recipe) throws Exception {
    JsonNode original = readReference(moduleRoot, recipe.path("priorView"));
    assertThat(original.path("objects")).hasSize(70);
    assertThat(original.path("relations")).hasSize(230);
    assertThat(original.path("records")).hasSize(1674);
    assertThat(original.path("scopes")).hasSize(56);
    assertThat(original.path("scenarios")).hasSize(6);
    String recipeText = recipe.toString();
    assertThat(recipeText)
        .doesNotContain(
            ".workspace/ontology-zero-model-catalog-remediation-experiment-20261028/view-data.json",
            ".workspace/ontology-zero-model-catalog-remediation-experiment-20261028/payload.json",
            ".workspace/ontology-zero-model-catalog-remediation-experiment-20261028/verification.json");
    assertThat(plan.toString())
        .doesNotContain(
            ".workspace/ontology-zero-model-catalog-remediation-experiment-20261028/view-data.json",
            ".workspace/ontology-zero-model-catalog-remediation-experiment-20261028/payload.json",
            ".workspace/ontology-zero-model-catalog-remediation-experiment-20261028/verification.json");
  }

  /** The retained E artifacts are read only after execution as expected results. */
  private static void assertAgainstEComparisonArtifacts(
      Path moduleRoot, JsonNode recipe, JsonNode derivedView) throws Exception {
    Path expectedDirectory =
        moduleRoot.resolve(
            ".workspace/ontology-zero-model-catalog-remediation-experiment-20261028");
    JsonNode expectedView =
        JSON.readTree(Files.readAllBytes(expectedDirectory.resolve("view-data.json")));
    JsonNode expectedPayload =
        JSON.readTree(Files.readAllBytes(expectedDirectory.resolve("payload.json")));
    JsonNode verification =
        JSON.readTree(Files.readAllBytes(expectedDirectory.resolve("verification.json")));
    JsonNode catalog = derivedView.path("effectiveCatalog");

    for (String field :
        List.of("objects", "relations", "records", "scopes", "scenarios", "overviewGraph")) {
      assertThat(catalog.path(field))
          .as("retained E comparison matches effectiveCatalog.%s exactly", field)
          .isEqualTo(expectedView.path(field));
    }
    assertGraphViewsById(expectedView.path("scopes"), catalog.path("scopes"), "scope");
    assertGraphViewsById(expectedView.path("scenarios"), catalog.path("scenarios"), "scenario");

    assertThat(expectedView.path("objects")).hasSize(69);
    assertThat(expectedView.path("relations")).hasSize(191);
    assertThat(expectedView.path("records")).hasSize(1565);
    assertThat(expectedView.path("scopes")).hasSize(56);
    assertThat(expectedView.path("scenarios")).hasSize(6);
    assertThat(expectedView.path("scopes").size() + expectedView.path("scenarios").size() + 1)
        .isEqualTo(63);
    assertThat(countByField(expectedView.path("objects"), "displayRole", "BUSINESS"))
        .isEqualTo(verification.path("counts").path("mainOntologies").asInt());
    assertThat(countByField(expectedView.path("objects"), "displayRole", "CONTENT"))
        .isEqualTo(verification.path("counts").path("contentEntries").asInt());
    assertThat(countByField(expectedView.path("records"), "kind", "properties"))
        .isEqualTo(verification.path("counts").path("propertiesAfter").asInt());
    assertThat(countByField(expectedView.path("records"), "kind", "dimensions"))
        .isEqualTo(verification.path("counts").path("dimensionsAfter").asInt());
    assertThat(verification.path("counts").path("rawOriginalRecords").asInt()).isEqualTo(1674);
    assertThat(verification.path("counts").path("activeBefore").asInt()).isEqualTo(1633);
    assertThat(verification.path("counts").path("activeAfter").asInt())
        .isEqualTo(expectedView.path("records").size());
    assertThat(verification.path("formalAdmission").asInt()).isZero();
    assertThat(verification.path("newBusinessModelCalls").asInt()).isZero();

    long propertyGroups = 0;
    long propertyAliases = 0;
    for (JsonNode alias : derivedView.path("aliases")) {
      if (!"properties".equals(alias.path("kind").asText())) continue;
      propertyGroups++;
      propertyAliases += Math.max(0, alias.path("members").size() - 1);
    }
    assertThat(propertyGroups).isEqualTo(54);
    assertThat(propertyAliases).isEqualTo(68);

    ObjectNode expectedPresentation = (ObjectNode) expectedPayload.path("data").deepCopy();
    for (JsonNode reference : recipe.path("retainedEvidence").path("meaningDispositions")) {
      JsonNode decision = readReference(moduleRoot, reference);
      String sourcePointer = decision.path("rawPointer").asText();
      assertThat(sourcePointer).startsWith("/data/");
      String presentationPointer = sourcePointer.substring("/data".length());
      assertThat(expectedPresentation.at(presentationPointer).isTextual()).isTrue();
      String parentPointer = presentationPointer.substring(0, presentationPointer.lastIndexOf('/'));
      JsonNode parent = expectedPresentation.at(parentPointer);
      assertThat(parent).isInstanceOf(ObjectNode.class);
      ((ObjectNode) parent).putNull("meaning");
    }
    assertThat(derivedView.path("presentationData"))
        .as("the full E presentation remains equal after only reviewed meaning leaves are isolated")
        .isEqualTo(expectedPresentation);

    JsonNode sentences = expectedPayload.at("/data/latestReviewed");
    assertThat(sentences).hasSize(23);
    assertThat(derivedView.at("/presentationData/latestReviewed")).isEqualTo(sentences);
    int witnessUses = 0;
    for (JsonNode sentence : sentences) witnessUses += sentence.path("witnesses").size();
    assertThat(witnessUses).isEqualTo(36);
    assertThat(verification.path("witnessUses").asInt()).isEqualTo(witnessUses);
    assertThat(verification.path("namedOwnerBindings").asInt()).isEqualTo(4);
    assertThat(verification.path("isolatedMeaningClaims").asInt()).isEqualTo(2);
    assertThat(countApplied(derivedView.path("dispositions"), "BIND_EXISTING_DEFINITION"))
        .isEqualTo(2);
    assertThat(countApplied(derivedView.path("dispositions"), "LITERAL_SOURCE_OBSERVATION"))
        .isEqualTo(2);
    assertThat(countApplied(derivedView.path("dispositions"), "QUARANTINE_MEANING")).isEqualTo(2);
  }

  private static int countByField(JsonNode rows, String field, String value) {
    int count = 0;
    for (JsonNode row : rows) if (value.equals(row.path(field).asText())) count++;
    return count;
  }

  private static int countApplied(JsonNode dispositions, String kind) {
    int count = 0;
    for (JsonNode disposition : dispositions) {
      if (kind.equals(disposition.path("kind").asText())
          && "APPLIED".equals(disposition.path("status").asText())) count++;
    }
    return count;
  }

  private static void assertExplicitAuxiliaryEvidence(Path moduleRoot, JsonNode recipe)
      throws Exception {
    Set<String> allowedRoles =
        Set.of(
            "ONTOLOGY_OUTCOME",
            "ONTOLOGY_RAW",
            "SENT_REQUEST",
            "RESPONSE",
            "SOURCE_MAP",
            "REVIEW_DECISION");
    Set<String> observedRoles = new HashSet<>(), identities = new HashSet<>();
    JsonNode evidence = recipe.path("retainedEvidence").path("auxiliaryEvidence");
    assertThat(evidence).isNotEmpty();
    for (JsonNode item : evidence) {
      String role = item.path("role").asText();
      String taskKey = item.path("taskKey").asText();
      JsonNode ref = item.path("ref");
      String path = ref.path("path").asText();
      String sha256 = ref.path("sha256").asText();
      String pointer = ref.path("pointer").asText();
      assertThat(allowedRoles).contains(role);
      assertThat(taskKey).isNotBlank();
      assertThat(path).isNotBlank();
      assertThat(sha256).matches("[0-9a-f]{64}");
      String identity =
          role + "\u0000" + taskKey + "\u0000" + path + "\u0000" + sha256 + "\u0000" + pointer;
      assertThat(identities.add(identity)).as("auxiliary evidence refs are unique").isTrue();
      JsonNode resolved = readReference(moduleRoot, ref);
      assertThat(resolved.isMissingNode()).as("evidence pointer %s resolves", pointer).isFalse();
      observedRoles.add(role);
    }
    assertThat(observedRoles)
        .contains(
            "ONTOLOGY_OUTCOME", "ONTOLOGY_RAW", "SENT_REQUEST", "RESPONSE", "REVIEW_DECISION");
  }

  private static String runId(String output) {
    Matcher matcher = Pattern.compile(RUN_ID_LINE).matcher(output);
    assertThat(matcher.find()).as("start output includes the new run ID").isTrue();
    return matcher.group(1);
  }

  private static void assertNoModelJobsWereStarted(Path configPath, String runId) throws Exception {
    JsonNode config = JSON.readTree(Files.readAllBytes(configPath));
    Path journal =
        Path.of(config.path("paths").path("journalDirectory").asText())
            .resolve("model-jobs")
            .resolve(runId.substring("analysis-run:".length()))
            .resolve("ontology-refinement");
    assertThat(Files.exists(journal))
        .as("the empty retained-view plan must not create model-job journal entries")
        .isFalse();
  }

  private static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private record Invocation(int exitCode, String output, String errors) {}
}
