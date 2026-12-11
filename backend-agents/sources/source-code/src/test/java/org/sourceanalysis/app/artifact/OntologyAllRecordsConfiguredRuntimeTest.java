package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
import org.sourceanalysis.app.analysis.knowledge.OntologySelectedCanonicalOutcomeReader;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;

/** Actual isolated CLI/Store/Reader sequence with the existing strictly simulated transport. */
class OntologyAllRecordsConfiguredRuntimeTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final Class<?> HOST = OntologyReadingDrivenConfiguredRuntimeTest.class;
  private static final Class<?> FIXTURE = nested("Fixture"), STAGE = nested("Stage");
  private static final String CONTRACT = "ontology-reading-driven-claim-review";
  @TempDir(cleanup = CleanupMode.ON_SUCCESS) Path temporaryDirectory;

  @Test
  void sourceLabelsReachBothSavedModelReviewsAndAuthenticatedFreshJvmReopen() throws Throwable {
    runAllRecords(true, "ontology-model-reading-with-source-labels");
  }

  @Test
  void actualCliReviewsAllModelRecordsAcrossOwnersWithoutManualMenus() throws Throwable {
    runAllRecords(false);
  }

  @Test
  void actualCliPublishesAndIndependentlyReopensSavedModelWithNativeRecordReferences() throws Throwable {
    runAllRecords(true);
  }

  @Test
  void confirmedObjectGroupUsesExactOriginsAndRetainsUnconfirmedEntries() {
    String digest = "a".repeat(64);
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + digest);
    ObjectNode document = JSON.createObjectNode();
    document.putObject("sourceBasis");
    ObjectNode view = document.putObject("derivedView");
    ObjectNode effective = view.putObject("effectiveCatalog");
    ArrayNode records = effective.putArray("objects"), relations = effective.putArray("relations");
    ArrayNode origins = view.putArray("origins"), tasks = view.putArray("tasks");
    for (String ref : List.of("list-item", "report-item", "requested-line", "source-line")) {
      records.addObject().put("id", ref).put("name", ref.endsWith("line") ? "Line" : "Item");
      objectGroupOrigin(origins, tasks, digest, ref, "entities");
    }
    ObjectNode witness = relations.addObject().put("id", "shared-master")
        .put("fromRef", "list-item").put("toRef", "report-item");
    witness.set("fromEntityRef", origins.get(0).path("nativeRef"));
    witness.set("toEntityRef", origins.get(1).path("nativeRef"));
    objectGroupOrigin(origins, tasks, digest, "shared-master", "relations");
    var artifact = new ArtifactView(run, BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
        new ArtifactReference(ArtifactId.parse("catalog:" + digest), new Sha256Digest(digest)),
        OntologyNativeReadingHandoff.publicationSchema("catalog", true), "application/json",
        new String(CODEC.encodeCanonical(document).copyToByteArray(), java.nio.charset.StandardCharsets.UTF_8));
    ObjectNode review = JSON.createObjectNode().put("schemaVersion", "ontology-object-group-review")
        .put("runId", run.value()).put("catalogSha256", digest);
    review.putObject("decision").put("outcome", "SAME").put("scope", "MASTER_RECORD_DEFINITION")
        .put("reviewerRef", "tester").put("approvalRef", "test:decision").put("confirmedAt", "2026-11-29T00:00:00Z");
    review.putArray("members").add(origins.get(0)).add(origins.get(1));
    review.set("evidence", origins.get(4));
    ObjectNode selected = OntologyReviewedComposition.inspectObjectGroup(artifact, review, digest, "list-item");
    assertThat(selected.path("entryCount").intValue()).isEqualTo(3);
    assertThat(selected.at("/selection/identityEvidence/definition")).isEqualTo(witness);
    assertThat(selected.at("/selection/members/0/answerRef/taskRef").asText()).isEqualTo("list-item");
    ObjectNode reversed = review.deepCopy();
    reversed.putArray("members").add(origins.get(1)).add(origins.get(0));
    assertThat(OntologyReviewedComposition.inspectObjectGroup(artifact, reversed, digest, "report-item"))
        .isEqualTo(selected);
    for (String ref : List.of("requested-line", "source-line")) {
      JsonNode separate = OntologyReviewedComposition.inspectObjectGroup(artifact, review, digest, ref).path("selection");
      assertThat(separate.path("entryRef").asText()).isEqualTo(ref);
      assertThat(separate.path("members").size()).isEqualTo(1);
    }
    ObjectNode wrongGroup = review.deepCopy();
    wrongGroup.putArray("members").add(origins.get(2)).add(origins.get(3));
    assertThatThrownBy(() -> OntologyReviewedComposition.inspectObjectGroup(artifact, wrongGroup, digest, null))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("OBJECT_GROUP_EVIDENCE_PARTICIPANTS_DIFFER");
    ObjectNode stale = review.deepCopy();
    ((ObjectNode) stale.path("members").get(0)).put("nativeValueSha256", "b".repeat(64));
    assertThatThrownBy(() -> OntologyReviewedComposition.inspectObjectGroup(artifact, stale, digest, null))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("OBJECT_GROUP_ORIGIN_MISMATCH");
    ObjectNode duplicate = review.deepCopy();
    duplicate.putArray("members").add(origins.get(0)).add(origins.get(0));
    assertThatThrownBy(() -> OntologyReviewedComposition.inspectObjectGroup(artifact, duplicate, digest, null))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("OBJECT_GROUP_DUPLICATE_MEMBER");
  }

  @Test
  void sharedSourceGroupRequiresOriginalDirectedRelationsAndTheExactSamePhysicalCitation() throws ReflectiveOperationException {
    String digest = "a".repeat(64);
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + digest);
    ObjectNode document = JSON.createObjectNode();
    document.putObject("sourceBasis");
    ObjectNode binding = document.putObject("nativeReviewBinding")
        .put("directorySha256", digest).put("sourcePacketSha256", digest);
    binding.putObject("privateInputRef");
    ObjectNode view = document.putObject("derivedView");
    ObjectNode effective = view.putObject("effectiveCatalog");
    ArrayNode records = effective.putArray("objects"), relations = effective.putArray("relations");
    ArrayNode origins = view.putArray("origins"), tasks = view.putArray("tasks");
    for (String ref : List.of("master-a", "master-b", "row-a", "row-b", "other-master")) {
      records.addObject().put("id", ref).put("name", ref).put("scope", ref + "-scope");
      objectGroupOrigin(origins, tasks, digest, ref, "entities");
    }
    ObjectNode directory = JSON.createObjectNode().put("schemaVersion", "ontology-issue-guided-native-handoff")
        .put("sourceKey", "fixture");
    ArrayNode originals = directory.putArray("records");
    directory.set("tasks", tasks);
    ObjectNode sourcePacket = JSON.createObjectNode();
    ObjectNode aliases = sourcePacket.putObject("taskSourceAliases");
    ObjectNode taskUnits = sourcePacket.putObject("taskCodeUnits");
    sourcePacket.putArray("codeUnits");
    sourcePacket.putArray("sourceUnits");
    String quote = "join registry r on x.key = r.id", body = "select x.key " + quote;
    String shared = addGroupSource(sourcePacket, "queries/primary.sql", digest, 80, body);
    String elsewhere = addGroupSource(sourcePacket, "queries/other.sql", digest, 80, body);
    String repeated = addGroupSource(sourcePacket, "queries/repeated.sql", digest, 80, body + " " + quote);
    ObjectNode provenance = JSON.createObjectNode(), authentication = provenance.putObject("taskAuthentication");
    ObjectNode review = JSON.createObjectNode().put("schemaVersion", "ontology-object-group-review-with-shared-source")
        .put("runId", run.value()).put("catalogSha256", digest);
    review.putObject("decision").put("outcome", "SAME").put("scope", "MASTER_RECORD_DEFINITION")
        .put("reviewerRef", "tester").put("approvalRef", "test:shared-source").put("confirmedAt", "2026-12-01T00:00:00Z");
    review.putArray("members").add(origins.get(0)).add(origins.get(1));
    ObjectNode evidence = review.putObject("evidence").put("sharedSourceRef", shared)
        .put("bodySha256", sha(body)).put("quoteSha256", sha(quote));
    evidence.putObject("quoteRangeInFile").put("startOffsetUtf16", 80 + body.indexOf(quote)).put("lengthUtf16", quote.length());
    ArrayNode witnesses = evidence.putArray("relations");
    for (int index = 0; index < 2; index++) {
      String ref = "edge-" + index;
      objectGroupOrigin(origins, tasks, digest, ref, "relations");
      ObjectNode relation = relations.addObject().put("fromRef", "row-" + (index == 0 ? "a" : "b"))
          .put("toRef", "master-" + (index == 0 ? "a" : "b")).put("condition", "condition-" + index);
      relation.set("fromEntityRef", origins.get(index + 2).path("nativeRef"));
      relation.set("toEntityRef", origins.get(index).path("nativeRef"));
      relation.putArray("evidence").addObject().put("sourceRef", "S1").put("quote", quote);
      ObjectNode original = originals.addObject().put("recordRef", ref).put("category", "relations");
      original.set("nativeValue", relation.deepCopy());
      relation.put("id", ref);
      ObjectNode origin = (ObjectNode) origins.get(index + 5);
      String valueDigest = sha(new String(CODEC.encodeCanonical(original.path("nativeValue")).copyToByteArray(),
          java.nio.charset.StandardCharsets.UTF_8));
      origin.put("nativeValueSha256", valueDigest);
      original.put("nativeValueSha256", valueDigest).set("nativeRef", origin.path("nativeRef"));
      original.putObject("originalAnchor").put("originalTaskKey", ref).put("sourceBasisKey", "fixture")
          .put("category", "relations").put("recordPath", "/ontology/relations/0")
          .put("originalPreimageSha256", valueDigest).put("originalRawSha256", digest)
          .put("originalResponseSha256", digest);
      authentication.putObject(ref).put("readable", true).put("originCheckpointRef", "checkpoint:" + digest);
      aliases.putObject(ref).put("S1", shared + "::slice");
      taskUnits.putArray(ref).add(shared + "::slice");
      witnesses.addObject().put("memberRef", index == 0 ? "master-a" : "master-b").put("citationPointer", "/evidence/0")
          .set("relation", origin);
    }

    var handoffConstructor = OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructors()[0];
    handoffConstructor.setAccessible(true);
    var handoff = (OntologyNativeReadingHandoff.VerifiedNativeHandoff) handoffConstructor.newInstance(
        null, directory, sourcePacket, provenance, List.of(), temporaryDirectory);
    var reviewsConstructor = OntologyReviewedComposition.VerifiedNativeReviews.class.getDeclaredConstructor(
        OntologyNativeReadingHandoff.VerifiedNativeHandoff.class, ObjectNode.class, ObjectNode.class, ObjectNode.class,
        ObjectNode.class, org.sourceanalysis.app.runtime.OntologyRunOutput.class,
        OntologyNativeReadingHandoff.VerifiedTaskGraph.class, String.class, List.class);
    reviewsConstructor.setAccessible(true);
    ObjectNode verifiedBinding = binding.deepCopy();
    verifiedBinding.remove("privateInputRef");
    var authority = reviewsConstructor.newInstance(handoff, view, JSON.createObjectNode(), JSON.createObjectNode(),
        verifiedBinding, null, null, digest, List.of());
    var artifact = new ArtifactView(run, BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
        new ArtifactReference(ArtifactId.parse("catalog:" + digest), new Sha256Digest(digest)),
        OntologyNativeReadingHandoff.publicationSchema("catalog", true), "application/json",
        new String(CODEC.encodeCanonical(document).copyToByteArray(), java.nio.charset.StandardCharsets.UTF_8));

    ObjectNode wrongEndpoint = review.deepCopy();
    ((ObjectNode) wrongEndpoint.at("/evidence/relations/0")).put("memberRef", "master-b");
    assertGroupRejection(artifact, wrongEndpoint, digest, authority, "OBJECT_GROUP_EVIDENCE_PARTICIPANTS_DIFFER");
    ObjectNode wrongCitation = review.deepCopy();
    ((ObjectNode) wrongCitation.at("/evidence/relations/0")).put("citationPointer", "/evidence/1");
    assertGroupRejection(artifact, wrongCitation, digest, authority, "OBJECT_GROUP_ORIGINAL_CITATION_INVALID");
    ObjectNode staleSource = review.deepCopy();
    ((ObjectNode) staleSource.path("evidence")).put("bodySha256", digest);
    assertGroupRejection(artifact, staleSource, digest, authority, "OBJECT_GROUP_SHARED_SOURCE_DRIFT");
    ObjectNode staleOrigin = review.deepCopy();
    ((ObjectNode) staleOrigin.at("/evidence/relations/0/relation")).put("nativeValueSha256", digest);
    assertGroupRejection(artifact, staleOrigin, digest, authority, "OBJECT_GROUP_ORIGIN_MISMATCH");
    ObjectNode duplicate = review.deepCopy();
    duplicate.putArray("members").add(origins.get(0)).add(origins.get(0));
    assertGroupRejection(artifact, duplicate, digest, authority, "OBJECT_GROUP_DUPLICATE_MEMBER");
    assertGroupRejection(artifact, review, digest, null, "OBJECT_GROUP_SOURCE_AUTHORITY_REQUIRED");
    for (var failure : Map.of(elsewhere, "OBJECT_GROUP_SHARED_SOURCE_MISMATCH", repeated,
        "OBJECT_GROUP_ORIGINAL_QUOTE_NOT_UNIQUE").entrySet()) {
      ((ObjectNode) aliases.path("edge-1")).put("S1", failure.getKey() + "::slice");
      taskUnits.putArray("edge-1").add(failure.getKey() + "::slice");
      assertGroupRejection(artifact, review, digest, authority, failure.getValue());
    }
    taskUnits.putArray("edge-1").add(elsewhere + "::slice");
    ((ObjectNode) aliases.path("edge-1")).put("S1", shared + "::slice");
    assertGroupRejection(artifact, review, digest, authority, "OBJECT_GROUP_ORIGINAL_SOURCE_NOT_REGISTERED");
    taskUnits.putArray("edge-1").add(shared + "::slice");
    ObjectNode selected = OntologyReviewedComposition.inspectObjectGroup(artifact, review, digest, "master-a", authority);
    assertThat(OntologyReviewedComposition.inspectObjectGroup(artifact, review, digest, "master-b", authority))
        .isEqualTo(selected);
    assertThat(selected.path("schemaVersion").asText()).isEqualTo("ontology-object-group-query-with-shared-source");
    assertThat(selected.path("entryCount").asInt()).isEqualTo(4);
    for (int i = 0; i < 2; i++)
      assertThat(selected.at("/selection/relations/" + i + "/definition")).isEqualTo(relations.get(i));
    assertThat(selected.at("/selection/identityEvidence/physical/path").asText()).isEqualTo("queries/primary.sql");
    ObjectNode outside = OntologyReviewedComposition.inspectObjectGroup(artifact, review, digest, "other-master", authority);
    assertThat(outside.at("/selection/members/0/definition/scope").asText()).isEqualTo("other-master-scope");
    assertThat(outside.at("/selection/identityEvidence").isMissingNode()).isTrue();
  }

  private static void assertGroupRejection(ArtifactView artifact, ObjectNode review, String digest,
      OntologyReviewedComposition.VerifiedNativeReviews authority, String reason) {
    assertThatThrownBy(() -> OntologyReviewedComposition.inspectObjectGroup(artifact, review, digest, "master-a", authority))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining(reason);
  }

  private static String addGroupSource(ObjectNode packet, String path, String sha256, int start, String body) {
    ObjectNode physical = JSON.createObjectNode().put("path", path).put("sha256", sha256);
    physical.putObject("range").put("startOffsetUtf16", start).put("lengthUtf16", body.length());
    String sourceRef = "native-source:" + sha(new String(CODEC.encodeCanonical(physical).copyToByteArray(),
        java.nio.charset.StandardCharsets.UTF_8));
    ((ArrayNode) packet.path("sourceUnits")).addObject().put("sourceRef", sourceRef).put("text", body)
        .put("bodySha256", sha(body)).set("physical", physical);
    ((ArrayNode) packet.path("codeUnits")).addObject().put("unitRef", sourceRef + "::slice").put("sourceRef", sourceRef)
        .put("physicalKind", "registered-physical-slice");
    return sourceRef;
  }

  private static String sha(String value) {
    return OntologyPublicationSupport.sha256Hex(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  private static void objectGroupOrigin(ArrayNode origins, ArrayNode tasks, String digest, String ref, String category) {
    origins.addObject().put("recordRef", ref).put("nativeValueSha256", digest)
        .putObject("nativeRef").put("taskRef", ref).put("category", category).put("path", "/ontology/" + category + "/0");
    tasks.addObject().put("taskRef", ref).put("originCheckpointRef", "checkpoint:" + digest)
        .put("responseFingerprint", digest).putObject("readingContext").putArray("businessUses");
  }

  private void runAllRecords(boolean savedModel) throws Throwable {
    runAllRecords(savedModel, "ontology-model-reading-with-shared-navigation");
  }

  private void runAllRecords(boolean savedModel, String projectionRule) throws Throwable {
    boolean sourceLabels = "ontology-model-reading-with-source-labels".equals(projectionRule);
    var owner = new OntologyReadingDrivenConfiguredRuntimeTest();
    owner.temporaryDirectory = temporaryDirectory;
    Object fixture = invoke("fixture", owner, new Class<?>[] {String.class, String.class},
        (savedModel ? "ordinary-saved-model-publication" : "ordinary-all-records-publication")
            + (sourceLabels ? "-source-labels" : ""),
        projectionRule);
    Path provider = (Path) value(value(fixture, "config"), "providerExecutable");
    String script = Files.readString(provider), responder = HOST.getName() + "$ScriptedOrdinaryCodex";
    assertThat(script).contains(responder);
    Files.writeString(provider, script.replace(responder, ScriptedAllKindsCodex.class.getName()));
    Object local = invoke("stage", owner, new Class<?>[] {FIXTURE, String.class, String.class, List.class},
        fixture, "ontology-single", null, List.of());
    Object joint = invoke("stage", owner, new Class<?>[] {FIXTURE, String.class, String.class, List.class},
        fixture, "ontology-catalog", null, List.of(value(local, "runId").toString()));
    Object source = invoke("nativeSource", null, new Class<?>[] {FIXTURE, STAGE, STAGE}, fixture, local, joint);
    Path capture = (Path) value(fixture, "capture");
    ObjectNode document = (ObjectNode) value(fixture, "document");
    Path journal = Path.of(document.at("/paths/journalDirectory").asText());
    Path root = capture.getParent();
    int firstLayerCalls = count(capture);
    Map<String, JsonNode> firstAnswers = new LinkedHashMap<>(), firstModels = new LinkedHashMap<>();
    Set<String> mixedKinds = new TreeSet<>();
    for (int index = 1; index <= firstLayerCalls; index++) {
      JsonNode answer = JSON.readTree(Files.readAllBytes(capture.resolve("exec-" + index + ".response")));
      firstAnswers.put(answer.path("taskRef").asText(), answer);
      firstModels.put(answer.path("taskRef").asText(), (JsonNode) invoke("capturedInput", null,
          new Class<?>[] {Path.class, int.class}, capture, index));
      if (index >= ((Number) value(joint, "first")).intValue()) mixedKinds.add(answer.path("kind").asText());
    }
    assertThat(mixedKinds).containsExactlyInAnyOrder("REFERENCE", "COMPUTATION", "BUSINESS_BINDING");
    int bindingRecords = 0;
    for (JsonNode answer : firstAnswers.values()) {
      if ("COMPUTATION".equals(answer.path("kind").asText())) assertThat(answer.at("/ontology/metrics")).isNotEmpty();
      if ("BUSINESS_BINDING".equals(answer.path("kind").asText())) for (JsonNode binding : answer.path("bindingResults")) {
        assertThat(binding.at("/ontology/measures")).isNotEmpty();
        for (JsonNode record : binding.at("/ontology/measures")) {
          bindingRecords++;
          assertThat(record.path("relatedRefs")).hasSize(1);
          JsonNode actual = record.at("/relatedRefs/0");
          assertThat(actual).isEqualTo(binding.path("bindingRef"));
          assertThat(firstAnswers.get(actual.path("taskRef").asText()).at(actual.path("path").asText()).isObject()).isTrue();
        }
      }
    }
    assertThat(bindingRecords).isPositive();
    ObjectNode initialView = allFirstLayerView(fixture, source, local, joint);
    Map<String, JsonNode> expectedRecords = new LinkedHashMap<>();
    Map<String, JsonNode> expectedNativeRefs = new LinkedHashMap<>();
    Set<String> expectedOwners = new TreeSet<>(), expectedKinds = new TreeSet<>();
    for (JsonNode origin : initialView.path("origins")) {
      String task = origin.at("/nativeRef/taskRef").asText();
      JsonNode original = firstAnswers.get(task).at(origin.at("/nativeRef/path").asText());
      assertThat(original.isObject()).isTrue();
      expectedRecords.put(origin.path("recordRef").asText(), original.deepCopy());
      expectedNativeRefs.put(origin.path("recordRef").asText(), origin.path("nativeRef").deepCopy());
      expectedOwners.add(task);
      expectedKinds.add(firstAnswers.get(task).path("kind").asText());
    }
    assertThat(expectedRecords).as("actual nonempty results from all four first-layer kinds").isNotEmpty();
    assertThat(expectedKinds).containsExactlyInAnyOrder("LOCAL", "REFERENCE", "COMPUTATION", "BUSINESS_BINDING");

    ObjectNode plan = JSON.createObjectNode().put("schemaVersion", OntologyNativeReadingHandoff.ISSUE_GUIDED_PLAN)
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW").put("serviceTier", "default")
        .put("nativeReadingRepresentation", "use-and-source-context").put("nativeMemberReviewContract", CONTRACT)
        .put("reviewPhase", "READ_CHECK_ONLY").put("ordinaryReviewScope", "ALL_MODEL_RECORDS");
    if (savedModel) plan.put("ordinaryInputRepresentation", "saved-model-with-native-record-refs");
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode((ModulePublicationReference) value(source, "first")));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode((ModulePublicationReference) value(source, "joint")));
    plan.putArray("tasks"); plan.putObject("readingBudget").put("maxNewStarts", 24).put("maxConcurrency", 1);
    assertThat(plan.has("selectedRecordRefs")).isFalse(); assertThat(plan.has("existingClaimQuestions")).isFalse();
    assertThat(plan.has("currentNativeReviewRun")).isFalse();
    Path planFile = root.resolve("all-records-plan.json");
    Files.write(planFile, CODEC.encodeCanonical(plan).copyToByteArray());
    ObjectNode configuration = document.deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode ontology = configuration.putObject("ontology");
    ontology.put("materialRunId", value(source, "materialRunId").toString());
    ontology.set("profile", document.at("/ontology/profile").deepCopy());
    ((ObjectNode) configuration.path("policies")).put("output", Path.of(
        "src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-issue-guided-native-review.json").toRealPath().toString());
    Path configFile = root.resolve("all-records-config.json");
    Files.write(configFile, CODEC.encodeCanonical(configuration).copyToByteArray());
    Map<Path, byte[]> originalPrivateFiles = snapshot(journal.resolve("model-jobs"));
    Map<Path, byte[]> originalRaws = new LinkedHashMap<>();
    for (int index = 1; index <= firstLayerCalls; index++) {
      Path raw = capture.resolve("exec-" + index + ".response"); originalRaws.put(raw, Files.readAllBytes(raw));
    }
    List<String> cohorts = children(journal.resolve("ontology-reading-budgets-v2"));

    Object started = cli(fixture, configFile, "start", "--target", "ontology-refinement",
        "--refinement-plan", planFile.toString(), "--format", "json");
    success(started);
    assertThat(count(capture)).as("planning cannot dispatch a simulated answer").isEqualTo(firstLayerCalls);
    String run = JSON.readTree(value(started, "output").toString()).path("runId").asText();
    Object executed = cli(fixture, configFile, "execute-step", "--target", "ontology-refinement", "--run", run,
        "--refinement-plan", planFile.toString(), "--format", "json");
    if (!Integer.valueOf(0).equals(value(executed, "exitCode")))
      assertThat(value(executed, "exitCode")).as("%s", invoke("failureDiagnostics", null,
          new Class<?>[] {FIXTURE, String.class, String.class, String.class, Object.class}, fixture, run,
          "ontology-refinement", "ALL_MODEL_RECORDS", executed)).isEqualTo(0);
    int afterReview = count(capture);
    assertThat(afterReview - firstLayerCalls).isPositive().isLessThanOrEqualTo(24);
    assertThat(children(journal.resolve("ontology-reading-budgets-v2"))).as("no sibling reading cohort").isEqualTo(cohorts);
    for (var original : originalPrivateFiles.entrySet())
      assertThat(Files.readAllBytes(original.getKey())).as("original private capture %s", original.getKey()).isEqualTo(original.getValue());
    for (var original : originalRaws.entrySet()) assertThat(Files.readAllBytes(original.getKey())).isEqualTo(original.getValue());

    Map<String, JsonNode> inputs = new LinkedHashMap<>(), answers = new LinkedHashMap<>();
    Map<String, String> prompts = new LinkedHashMap<>();
    Set<String> actualMaterialOwners = new TreeSet<>(), actualMaterialKinds = new TreeSet<>();
    boolean deliveredFileLabel = false;
    for (int index = firstLayerCalls + 1; index <= afterReview; index++) {
      JsonNode schema = JSON.readTree(Files.readAllBytes(capture.resolve("exec-" + index + ".schema")));
      assertThat(schema.at("/properties/schemaVersion/const").asText()).isEqualTo(CONTRACT + "-response");
      assertThat(schema.toString()).doesNotContain("scoped-atomic-correction-response", "changes");
      JsonNode input = (JsonNode) invoke("capturedInput", null, new Class<?>[] {Path.class, int.class}, capture, index);
      JsonNode answer = JSON.readTree(Files.readAllBytes(capture.resolve("exec-" + index + ".response")));
      String task = answer.path("taskRef").asText();
      inputs.put(task, input); answers.put(task, answer);
      prompts.put(task, Files.readString(capture.resolve("exec-" + index + ".prompt")));
      assertThat(input.has("actualProposal")).isFalse(); assertThat(input.has("atoms")).isFalse();
      assertThat(input.at("/evidenceMaterial/sourceUnits").isArray()).isTrue();
      assertThat(input.at("/evidenceMaterial/sourceUnits")).isNotEmpty();
      actualMaterialOwners.add(input.at("/evidenceMaterial/task/taskRef").asText());
      actualMaterialKinds.add(input.at("/evidenceMaterial/task/kind").asText());
      for (JsonNode record : input.path("records")) {
        assertThat(record.path("value")).isEqualTo(expectedRecords.get(record.path("recordRef").asText()));
        if (savedModel) {
          assertThat(record.size()).isEqualTo(4);
          assertThat(record.path("nativeRef")).isEqualTo(expectedNativeRefs.get(record.path("recordRef").asText()));
        } else assertThat(record.has("nativeRef")).isFalse();
      }
      if (sourceLabels) {
        JsonNode material = input.path("evidenceMaterial");
        assertThat(material).isEqualTo(firstModels.get(material.at("/task/taskRef").asText()));
        assertThat(material.path("sourceLabels").isObject()).isTrue();
        deliveredFileLabel |= !material.path("sourceLabels").isEmpty();
      }
      if (savedModel) {
        assertThat(input.at("/evidenceMaterial/readingColumnShapes").isObject()).isTrue();
        assertThat(Files.readString(capture.resolve("exec-" + index + ".prompt")))
            .contains("只解释 /evidenceMaterial", "本轮回答严格服从当前JSON Schema");
      }
    }
    assertThat(actualMaterialOwners).isEqualTo(expectedOwners);
    assertThat(actualMaterialKinds).isEqualTo(expectedKinds);

    Object queried = cli(fixture, configFile, "artifact", "--run", run, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
    success(queried);
    JsonNode catalog = JSON.readTree(value(queried, "output").toString());
    assertThat(catalog.at("/nativeReviewBinding/ordinaryReviewScope").asText()).isEqualTo("ALL_MODEL_RECORDS");
    Map<String, Integer> reviewed = new LinkedHashMap<>();
    Set<String> opinionTasks = new TreeSet<>();
    for (JsonNode receipt : catalog.at("/nativeReviewBinding/existingClaimReviews")) {
      assertThat(receipt.path("adoption").asText()).isEqualTo("NOT_APPLIED");
      assertThat(receipt.path("pairState").asText()).isEqualTo("AGREED");
      assertThat(receipt.path("targetRefs")).hasSize(1);
      String ref = receipt.at("/targetRefs/0").asText(); reviewed.merge(ref, 1, Integer::sum);
      String question = receipt.path("questionRef").asText();
      String read = receipt.at("/reading/taskRef").asText(), check = receipt.at("/independentCheck/taskRef").asText();
      opinionTasks.add(read); opinionTasks.add(check);
      assertThat(read).isNotEqualTo(check);
      for (String field : List.of("schemaVersion", "scopeRef", "sourceBasis", "records", "questions", "evidenceMaterial", "providedEvidence"))
        assertThat(inputs.get(check).path(field)).as("independent readers share %s", field).isEqualTo(inputs.get(read).path(field));
      for (String side : List.of("reading", "independentCheck")) {
        String physical = receipt.path(side).path("taskRef").asText();
        JsonNode completeAnswer = answers.get(physical).path("questionAnswers").path(question);
        assertThat(receipt.path(side).path("answer")).isEqualTo(completeAnswer);
        assertThat(completeAnswer.path("reason").asText()).startsWith("SIMULATED_PRIVATE_OPINION:");
        assertThat(completeAnswer.path("limitations")).isNotEmpty();
      }
      assertThat(prompts.get(check)).doesNotContain(receipt.at("/reading/answer/reason").asText());
    }
    if (sourceLabels) assertThat(deliveredFileLabel).as("both actual Provider roles inherit authenticated file labels").isTrue();
    assertThat(reviewed.keySet()).isEqualTo(expectedRecords.keySet());
    assertThat(reviewed.values()).containsOnly(1);
    assertThat(opinionTasks).containsExactlyInAnyOrderElementsOf(inputs.keySet());
    Map<String, JsonNode> published = new LinkedHashMap<>();
    for (JsonNode record : catalog.at("/derivedView/effectiveCatalog/records")) published.put(record.path("id").asText(), record);
    assertThat(published.keySet()).isEqualTo(expectedRecords.keySet());
    for (var entry : expectedRecords.entrySet()) entry.getValue().fields().forEachRemaining(field ->
        assertThat(published.get(entry.getKey()).path(field.getKey())).isEqualTo(field.getValue()));
    invoke("assertFiveNativeFiles", null, new Class<?>[] {Path.class, String.class}, configFile, run);
    for (String key : List.of("ONTOLOGY_VIEW_MARKDOWN", "ONTOLOGY_VIEW_HTML")) {
      Object exported = cli(fixture, configFile, "artifact", "--run", run, "--key", key, "--max-bytes", "8000000");
      success(exported);
      if ("ONTOLOGY_VIEW_HTML".equals(key))
        assertThat(value(exported, "output").toString()).contains("id=\"experiment-data\"", "id=\"historical\"", "data-panel=\"panorama\"");
      String text = value(exported, "output").toString();
      assertThat(text).contains("NOT_APPLIED", "AGREED", "UNRESOLVED", "SIMULATED_PRIVATE_OPINION:");
      for (JsonNode receipt : catalog.at("/nativeReviewBinding/existingClaimReviews")) {
        assertThat(text).contains(receipt.at("/reading/answer/reason").asText(), receipt.at("/independentCheck/answer/reason").asText());
      }
    }
    Object coverageExport = cli(fixture, configFile, "artifact", "--run", run, "--key", "ONTOLOGY_COVERAGE", "--max-bytes", "8000000");
    success(coverageExport);
    assertThat(count(capture)).as("fresh JVM artifact reads cannot dispatch a provider").isEqualTo(afterReview);
    if (sourceLabels) {
      boolean tampered = false;
      for (var original : originalPrivateFiles.entrySet()) {
        if (!original.getKey().getFileName().toString().equals("ontology-outcome.json")) continue;
        ObjectNode saved = (ObjectNode) JSON.readTree(original.getValue());
        JsonNode request = saved.at("/preparedSnapshot/request");
        if (!request.path("untrustedInputBase64").isTextual()) continue;
        ObjectNode model = (ObjectNode) JSON.readTree(java.util.Base64.getDecoder().decode(request.path("untrustedInputBase64").asText()));
        if (model.path("sourceLabels").isEmpty()) continue;
        ((ObjectNode) model.path("sourceLabels")).put(model.path("sourceLabels").fieldNames().next(), "other/Injected.vue");
        ((ObjectNode) request).put("untrustedInputBase64", java.util.Base64.getEncoder().encodeToString(CODEC.encodeCanonical(model).copyToByteArray()));
        try {
          Files.write(original.getKey(), CODEC.encodeCanonical(saved).copyToByteArray());
          Object rejected = cli(fixture, configFile, "artifact", "--run", run, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
          assertThat(value(rejected, "exitCode")).as("fresh JVM authenticates the source-label capture").isEqualTo(2);
          assertThat(value(rejected, "output").toString()).isBlank();
        } finally { Files.write(original.getKey(), original.getValue()); }
        Object restored = cli(fixture, configFile, "artifact", "--run", run, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
        success(restored);
        assertThat(JSON.readTree(value(restored, "output").toString())).isEqualTo(catalog);
        tampered = true; break;
      }
      assertThat(tampered).as("an actual labeled first-layer capture must be authenticated").isTrue();
      assertThat(count(capture)).as("capture rejection and restored reopening never dispatch").isEqualTo(afterReview);
    }
  }

  @Test
  void missingPrivateOutcomeBlocksOnlyItsOwnerWhileIndependentRecordsAreReviewed() throws Throwable {
    var owner = new OntologyReadingDrivenConfiguredRuntimeTest(); owner.temporaryDirectory = temporaryDirectory;
    Object fixture = invoke("fixture", owner, new Class<?>[] {String.class}, "ordinary-missing-private-owner");
    Object local = invoke("stage", owner, new Class<?>[] {FIXTURE, String.class, String.class, List.class},
        fixture, "ontology-single", null, List.of());
    Object joint = invoke("stage", owner, new Class<?>[] {FIXTURE, String.class, String.class, List.class},
        fixture, "ontology-catalog", null, List.of(value(local, "runId").toString()));
    Object source = invoke("nativeSource", null, new Class<?>[] {FIXTURE, STAGE, STAGE}, fixture, local, joint);
    ObjectNode document = (ObjectNode) value(fixture, "document");
    Path capture = (Path) value(fixture, "capture"), root = capture.getParent();
    Path journal = Path.of(document.at("/paths/journalDirectory").asText());
    ObjectNode initialView = (ObjectNode) value(source, "initialView");
    Set<String> referenceOwners = new TreeSet<>(), blockedRecords = new TreeSet<>();
    for (JsonNode task : initialView.path("tasks")) if ("REFERENCE".equals(task.path("kind").asText()))
      referenceOwners.add(task.path("taskRef").asText());
    String missingOwner = null;
    for (JsonNode origin : initialView.path("origins")) if (referenceOwners.contains(origin.at("/nativeRef/taskRef").asText())) {
      missingOwner = origin.at("/nativeRef/taskRef").asText(); break;
    }
    assertThat(missingOwner).as("a real published reference owner is needed for this boundary").isNotNull();
    for (JsonNode origin : initialView.path("origins")) if (missingOwner.equals(origin.at("/nativeRef/taskRef").asText()))
      blockedRecords.add(origin.path("recordRef").asText());
    assertThat(blockedRecords).isNotEmpty();
    List<Path> privateOutcomes = new ArrayList<>();
    try (var paths = Files.walk(journal.resolve("model-jobs"))) {
      for (Path path : paths.filter(Files::isRegularFile).filter(path -> path.getFileName().toString().equals("ontology-outcome.json")).toList())
        if (missingOwner.equals(JSON.readTree(Files.readAllBytes(path)).path("taskRef").asText())) privateOutcomes.add(path);
    }
    assertThat(privateOutcomes).hasSize(1);
    Path unavailable = root.resolve("isolated-unavailable-private-outcome.json");
    byte[] originalOutcome = Files.readAllBytes(privateOutcomes.get(0));
    Files.move(privateOutcomes.get(0), unavailable);
    // Re-enter the real public issuer after the isolated omission; no verified token is fabricated.
    Object afterOmission = invoke("nativeSource", null, new Class<?>[] {FIXTURE, STAGE, STAGE}, fixture, local, joint);
    assertThat(((ObjectNode) value(afterOmission, "initialView")).path("effectiveCatalog"))
        .isEqualTo(initialView.path("effectiveCatalog"));

    ObjectNode plan = JSON.createObjectNode().put("schemaVersion", OntologyNativeReadingHandoff.ISSUE_GUIDED_PLAN)
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW").put("serviceTier", "default")
        .put("nativeReadingRepresentation", "use-and-source-context").put("nativeMemberReviewContract", CONTRACT)
        .put("reviewPhase", "READ_CHECK_ONLY").put("ordinaryReviewScope", "ALL_MODEL_RECORDS");
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode((ModulePublicationReference) value(source, "first")));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode((ModulePublicationReference) value(source, "joint")));
    plan.putArray("tasks"); plan.putObject("readingBudget").put("maxNewStarts", 24).put("maxConcurrency", 1);
    Path planFile = root.resolve("all-records-plan.json"); Files.write(planFile, CODEC.encodeCanonical(plan).copyToByteArray());
    ObjectNode configuration = document.deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode ontology = configuration.putObject("ontology").put("materialRunId", value(source, "materialRunId").toString());
    ontology.set("profile", document.at("/ontology/profile").deepCopy());
    ((ObjectNode) configuration.path("policies")).put("output", Path.of(
        "src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-issue-guided-native-review.json").toRealPath().toString());
    Path configFile = root.resolve("all-records-config.json"); Files.write(configFile, CODEC.encodeCanonical(configuration).copyToByteArray());
    int before = count(capture);
    Object started = cli(fixture, configFile, "start", "--target", "ontology-refinement", "--refinement-plan", planFile.toString(), "--format", "json");
    success(started);
    assertThat(count(capture)).isEqualTo(before);
    String run = JSON.readTree(value(started, "output").toString()).path("runId").asText();
    Object executed = cli(fixture, configFile, "execute-step", "--target", "ontology-refinement", "--run", run,
        "--refinement-plan", planFile.toString(), "--format", "json");
    success(executed);
    int after = count(capture); assertThat(after - before).isPositive();
    for (int index = before + 1; index <= after; index++) {
      JsonNode input = (JsonNode) invoke("capturedInput", null, new Class<?>[] {Path.class, int.class}, capture, index);
      assertThat(input.at("/evidenceMaterial/task/taskRef").asText()).isNotEqualTo(missingOwner);
    }
    Object queried = cli(fixture, configFile, "artifact", "--run", run, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
    success(queried); JsonNode catalog = JSON.readTree(value(queried, "output").toString());
    Set<String> retainedBlocked = new TreeSet<>(); int complete = 0;
    for (JsonNode receipt : catalog.at("/nativeReviewBinding/existingClaimReviews")) {
      assertThat(receipt.path("adoption").asText()).isEqualTo("NOT_APPLIED");
      String ref = receipt.at("/targetRefs/0").asText();
      if (blockedRecords.contains(ref)) {
        retainedBlocked.add(ref); assertThat(receipt.path("pairState").asText()).isEqualTo("INCOMPLETE");
        assertThat(receipt.has("reading")).isFalse(); assertThat(receipt.has("independentCheck")).isFalse();
      } else if (receipt.path("pairState").asText().equals("AGREED")) complete++;
    }
    assertThat(retainedBlocked).isEqualTo(blockedRecords); assertThat(complete).isPositive();
    Object coverageResult = cli(fixture, configFile, "artifact", "--run", run, "--key", "ONTOLOGY_COVERAGE", "--max-bytes", "8000000");
    success(coverageResult); JsonNode coverage = JSON.readTree(value(coverageResult, "output").toString());
    boolean blocked = false;
    for (JsonNode disposition : coverage.at("/execution/dispositions"))
      blocked |= "BLOCKED".equals(disposition.path("state").asText())
          && "READING_DRIVEN_SOURCE_UNAVAILABLE".equals(disposition.path("reason").asText());
    assertThat(blocked).isTrue();
    assertThat(Files.readAllBytes(unavailable)).isEqualTo(originalOutcome);
    assertThat(Files.exists(privateOutcomes.get(0))).isFalse();
    assertThat(count(capture)).as("queries cannot retry the unavailable owner").isEqualTo(after);
  }

  /** Reopens all actual stage owners, including the nonempty C/B results, through the public issuer. */
  private static ObjectNode allFirstLayerView(Object fixture, Object source, Object local, Object joint) throws Throwable {
    Path configFile = (Path) value(value(fixture, "config"), "configFile");
    Object configuration = fixtureHelper("configuredConfiguration", new Class<?>[] {Path.class}, configFile);
    Object opened = fixtureHelper("configuredStores", new Class<?>[] {Object.class}, configuration);
    try (AutoCloseable ignored = (AutoCloseable) opened) {
      RunStoreHandle store = (RunStoreHandle) value(opened, "store");
      var firstRequest = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store,
          AnalysisRunId.parse(value(local, "runId").toString())).request();
      var jointRequest = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store,
          AnalysisRunId.parse(value(joint, "runId").toString())).request();
      var modules = (CanonicalModuleArtifactStore) value(opened, "outputModules");
      var first = (ModulePublicationReference) value(source, "first");
      var catalog = (ModulePublicationReference) value(source, "joint");
      String sourceKey = OntologyPublicationSupport.sourceKeyFor(firstRequest.selectedSourceBasis());
      var graph = OntologyNativeReadingHandoff.authenticateTaskGraph(modules, first, sourceKey);
      Set<String> localRefs = new TreeSet<>(), jointRefs = new TreeSet<>();
      for (JsonNode task : graph.toJson().path("tasks")) {
        String ref = task.path("taskRef").asText();
        if ("LOCAL".equals(task.path("kind").asText()) && firstRequest.ontologyInputs().selectedTaskRefs().contains(ref)) localRefs.add(ref);
        if (!"LOCAL".equals(task.path("kind").asText()) && jointRequest.ontologyInputs().selectedTaskRefs().contains(ref)) jointRefs.add(ref);
      }
      String receipt = firstRequest.ontologyInputs().scopeSelection().receiptSha256();
      var selections = List.of(
          OntologySelectedCanonicalOutcomeReader.openWithFailedDispositions(modules, first, localRefs, sourceKey, receipt),
          OntologySelectedCanonicalOutcomeReader.openWithFailedDispositions(modules, catalog, jointRefs, sourceKey, receipt));
      Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
      Method factory = runtime.getDeclaredMethod("refinementSourceReader", opened.getClass()); factory.setAccessible(true);
      var reader = (PreparedVerifiedSourceTextReader) factory.invoke(null, opened);
      Path journal = Path.of(((ObjectNode) value(fixture, "document")).at("/paths/journalDirectory").asText());
      return OntologyNativeReadingHandoff.authenticateIssueGuided(selections, firstRequest.selectedSourceBasis(),
          reader, journal, true).currentView();
    }
  }

  private static Object fixtureHelper(String name, Class<?>[] types, Object... args) throws Throwable {
    Method method = OntologyUseConfiguredRuntimeTest.class.getDeclaredMethod(name, types); method.setAccessible(true);
    try { return method.invoke(null, args); }
    catch (InvocationTargetException failure) { throw failure.getCause(); }
  }

  /** All-record fixture only: neutral arbitrary model values, never a business-correctness oracle. */
  public static final class ScriptedAllKindsCodex {
    public static void main(String[] args) throws Exception {
      OntologyReadingDrivenConfiguredRuntimeTest.ScriptedOrdinaryCodex.main(args);
      JsonNode schema = JSON.readTree(Files.readAllBytes(Path.of(args[0])));
      String kind = schema.at("/properties/kind/const").asText();
      if (!Set.of("COMPUTATION", "BUSINESS_BINDING").contains(kind)) return;
      ObjectNode raw = (ObjectNode) JSON.readTree(Files.readAllBytes(Path.of(args[1])));
      if (kind.equals("COMPUTATION")) {
        record((ObjectNode) raw.path("ontology"), "metrics", "simulated arbitrary computation");
      } else {
        for (JsonNode value : raw.path("bindingResults")) {
          ObjectNode binding = (ObjectNode) value;
          ObjectNode actualRef = (ObjectNode) binding.path("bindingRef");
          ObjectNode record = record((ObjectNode) binding.path("ontology"), "measures", "simulated arbitrary binding");
          // The existing responder copied this exact relationRef from the actual availableBindings input.
          record.withArray("relatedRefs").add(actualRef.deepCopy());
        }
      }
      Files.write(Path.of(args[1]), CODEC.encodeCanonical(raw).copyToByteArray());
    }

    private static ObjectNode record(ObjectNode ontology, String category, String label) {
      ObjectNode record = ontology.withArray(category).addObject().put("businessName", label)
          .put("meaning", "Simulated arbitrary model value; no business correctness or adoption");
      for (String field : List.of("relatedRefs", "conditions", "evidence", "limitations", "details")) record.putArray(field);
      return record;
    }
  }

  private static Object cli(Object fixture, Path configuration, String operation, String... args) throws Throwable {
    return invoke("cliAt", null, new Class<?>[] {FIXTURE, Path.class, String.class, String[].class}, fixture, configuration, operation, args);
  }
  private static void success(Object result) throws Throwable {
    assertThat(value(result, "exitCode")).as("stdout: %s\nstderr: %s", value(result, "output"), value(result, "errors")).isEqualTo(0);
  }
  private static Object value(Object record, String name) throws Throwable {
    Method method = record.getClass().getDeclaredMethod(name); method.setAccessible(true); return method.invoke(record);
  }
  private static Object invoke(String name, Object receiver, Class<?>[] types, Object... args) throws Throwable {
    Method method = HOST.getDeclaredMethod(name, types); method.setAccessible(true);
    try { return method.invoke(receiver, args); }
    catch (InvocationTargetException failure) { throw failure.getCause(); }
  }
  private static Class<?> nested(String name) {
    try { return Class.forName(HOST.getName() + "$" + name); }
    catch (ClassNotFoundException missing) { throw new AssertionError(missing); }
  }
  private static int count(Path capture) throws Throwable {
    return (Integer) invoke("count", null, new Class<?>[] {Path.class}, capture);
  }
  private static List<String> children(Path directory) throws Exception {
    try (var files = Files.list(directory)) { return files.map(path -> path.getFileName().toString()).sorted().toList(); }
  }
  private static Map<Path, byte[]> snapshot(Path directory) throws Exception {
    Map<Path, byte[]> files = new LinkedHashMap<>();
    try (var paths = Files.walk(directory)) {
      for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) files.put(path, Files.readAllBytes(path));
    }
    return files;
  }
}
