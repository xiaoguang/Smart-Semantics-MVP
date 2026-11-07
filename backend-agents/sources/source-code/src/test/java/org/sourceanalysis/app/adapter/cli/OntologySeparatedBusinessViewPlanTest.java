package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Closed private-wire checks for the two separated business-view plan profiles. */
class OntologySeparatedBusinessViewPlanTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String PLAN_SCHEMA = "ontology-refinement-plan-v10";
  private static final String ADOPTION_PLAN_SCHEMA = "ontology-refinement-plan-v11";

  @TempDir Path temporaryDirectory;

  @Test
  void compactFreezeAcceptsNullablePromptDigestButRejectsMalformedOrMismatchedControls() throws Exception {
    ObjectNode controls = JSON.createObjectNode();
    controls.put("toolchainSha256", "a".repeat(64));
    controls.put("profileSha256", "b".repeat(64));
    controls.put("schemaBundleSha256", "c".repeat(64));
    controls.putNull("promptBundleSha256");
    controls.putObject("artifactPolicyRegistryRef")
        .put("artifactId", "artifact-policy-registry:" + "d".repeat(64))
        .put("sha256", "e".repeat(64));
    ObjectNode resources = JSON.createObjectNode()
        .put("schemaBundleSha256", "c".repeat(64)).put("toolchainSha256", "a".repeat(64));
    Method validator;
    try {
      validator = Class.forName(RUNTIME).getDeclaredMethod("validateCompactControls", ObjectNode.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("compact control validation must accept a nullable prompt digest", missing);
    }
    validator.setAccessible(true);
    invoke(validator, null, controls, resources);
    invoke(validator, null, controls.deepCopy().put("promptBundleSha256", "f".repeat(64)), resources);
    ObjectNode malformed = controls.deepCopy();
    malformed.put("promptBundleSha256", "not-a-hash");
    assertThatThrownBy(() -> invoke(validator, null, malformed, resources))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode mismatched = resources.deepCopy().put("toolchainSha256", "f".repeat(64));
    assertThatThrownBy(() -> invoke(validator, null, controls, mismatched))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void compactPlanRequiresBothRegisteredInputsAndNoNewTasksOrDecisions() throws Exception {
    ObjectNode plan = commonPlan("DERIVE_REVIEWED_BUSINESS_VIEW");
    plan.put("schemaVersion", "ontology-refinement-plan-v16");
    plan.set("semanticHandoffCheckpoint", metadata(baseReference()));
    plan.set("baseViewCheckpoint", metadata(secondReference()));
    assertThat(loadPlan(writePlan("compact-v16.json", plan))).isNotNull();
    assertRejected("missing handoff", plan, p -> p.remove("semanticHandoffCheckpoint"));
    assertRejected("missing semantic input", plan, p -> p.remove("baseViewCheckpoint"));
    assertRejected("identical inputs", plan, p -> p.set("baseViewCheckpoint", metadata(baseReference())));
    assertRejected("new decision", plan, p -> p.put("decision", "APPLY"));
    assertRejected("new task", plan, p -> p.withArray("tasks").add("read-again"));
  }

  @Test
  void scopedReferencePlanSelectsExistingRecordsAndCannotSupplyAnAdoptionAnswer() throws Exception {
    ObjectNode plan = derivePlan();
    plan.put("schemaVersion", "ontology-refinement-plan-v15");
    plan.set("baseViewCheckpoint", plan.remove("semanticHandoffCheckpoint"));
    ObjectNode selection = plan.putObject("selection").put("schemaVersion", "ontology-scoped-reference-selection-v1");
    ObjectNode scope = selection.putArray("scopes").addObject().put("legacyTypeRef", "old-type").put("queryUseRef", "query-use");
    scope.putArray("pairs").addObject().put("oldRecordRef", "old-link").put("currentRecordRef", "current-link");
    assertThat(loadPlan(writePlan("scoped-reference.json", plan))).isNotNull();
    assertRejected("caller cannot author adoption", plan, p -> p.put("decision", "APPLY_VIEW"));
    assertRejected("nonempty model tasks", plan, p -> p.withArray("tasks").add("read-again"));
  }

  @Test
  void acceptsBothSeparatedProfilesWithoutOpeningDeclaredArchiveFiles() throws Exception {
    ObjectNode sealPlan = sealPlan();
    ObjectNode derivePlan = derivePlan();

    assertThat(Files.exists(temporaryDirectory.resolve("retained-recipe.json"))).isFalse();
    assertThat(Files.exists(temporaryDirectory.resolve("archive-inventory.json"))).isFalse();
    assertThat(loadPlan(writePlan("seal.json", sealPlan))).isNotNull();
    assertThat(loadPlan(writePlan("derive.json", derivePlan))).isNotNull();
  }

  @Test
  void rejectsUnknownSchemaProfilesCrossProfileFieldsExtraKeysAndTasks() throws Exception {
    assertRejected(
        "unknown schema",
        plan -> plan.put("schemaVersion", "ontology-refinement-plan-v9"));
    assertRejected("unknown profile", plan -> plan.put("profile", "UNKNOWN"));
    assertRejected(
        "derive profile carrying a seal-only field",
        derivePlan(),
        plan -> plan.set("currentCheckpoint", metadata(baseReference())));
    assertRejected(
        "seal profile carrying a derive-only field",
        plan -> plan.set("semanticHandoffCheckpoint", metadata(baseReference())));
    assertRejected("unknown field", plan -> plan.put("unexpected", true));
    assertRejected("nonempty tasks", plan -> plan.putArray("tasks").addObject());
  }

  @Test
  void rejectsMissingOrMisaddressedCheckpointsAndMalformedFileDeclarations() throws Exception {
    assertRejected("missing reviewed checkpoint", plan -> plan.remove("reviewedCheckpoint"));
    assertRejected(
        "wrong checkpoint address",
        plan -> plan.set("currentCheckpoint", metadata(referenceAtWrongAddress())));
    assertRejected(
        "file path with the wrong type",
        plan -> plan.with("retainedRecipe").put("file", 7));
    assertRejected(
        "archive hash with the wrong type",
        plan -> plan.with("archiveInventory").put("sha256", 9));
    assertRejected(
        "malformed review outcome digest",
        plan -> plan.with("correspondenceReview").put("outcomeSha256", "not-a-sha256"));
    assertRejected(
        "empty correspondence task key",
        plan -> plan.with("correspondenceReview").put("taskKey", " "));
    assertRejected(
        "non-hex run id",
        plan -> plan.with("correspondenceReview").put("runId", "not-hex"));
  }

  @Test
  void detectsNewDerivePlanWithAdoptionFile() throws Exception {
    Path adoptionPath = temporaryDirectory.resolve("adoption-plan.json");
    ObjectNode plan = derivePlanV11();

    assertThat(Files.exists(adoptionPath)).isFalse();
    assertThat(loadPlan(writePlan("derive-v11.json", plan))).isNotNull();
    assertThat(Files.exists(adoptionPath)).isFalse();
  }

  @Test
  void independentSourcePlanHasItsOwnVersionAndKeepsClosedFields() throws Exception {
    ObjectNode plan = derivePlanV11();
    plan.put("schemaVersion", "ontology-refinement-plan-v12");
    assertThat(loadPlan(writePlan("derive-independent.json", plan))).isNotNull();
    assertRejected("source qualification seal is unsupported", sealPlan(),
        value -> value.put("schemaVersion", "ontology-refinement-plan-v12"));
  }

  @Test
  void rejectsV11SealAndMissingAdoption() throws Exception {
    assertRejected(
        "v11 SEAL profile",
        sealPlan(),
        plan -> plan.put("schemaVersion", ADOPTION_PLAN_SCHEMA));

    ObjectNode missingAdoption = derivePlanV11();
    missingAdoption.remove("adoptionPlan");
    assertRejected("v11 DERIVE missing adoptionPlan", missingAdoption, plan -> {});
  }

  @Test
  void readsNonExecutableAdoptionPlanAndRejectsSymlink() throws Exception {
    ObjectNode adoption =
        JSON.createObjectNode().put("schemaVersion", "ontology-current-view-adoption-plan-v1");
    byte[] adoptionBytes = CANONICAL.encodeCanonical(adoption).copyToByteArray();
    Path adoptionPath = temporaryDirectory.resolve("non-executable-adoption.json");
    Files.write(adoptionPath, adoptionBytes);
    assertThat(Files.isExecutable(adoptionPath)).isFalse();

    ObjectNode plan = derivePlanV11();
    plan.set(
        "adoptionPlan",
        JSON.createObjectNode()
            .put("file", adoptionPath.toAbsolutePath().toString())
            .put("sha256", sha256(adoptionBytes)));
    Object loadedPlan = loadPlan(writePlan("derive-v11-with-adoption.json", plan));
    Method declarationAccessor = loadedPlan.getClass().getDeclaredMethod("adoptionPlan");
    declarationAccessor.setAccessible(true);
    Object declaration = invoke(declarationAccessor, loadedPlan);
    Method readAdoptionPlan =
        OntologyConfiguredRuntime.class.getDeclaredMethod(
            "readSeparatedAdoptionPlan", declaration.getClass());
    readAdoptionPlan.setAccessible(true);

    ObjectNode loadedAdoption = (ObjectNode) invoke(readAdoptionPlan, null, declaration);

    assertThat(loadedAdoption).isEqualTo(adoption);

    Path symlink = temporaryDirectory.resolve("adoption-plan-link.json");
    Files.createSymbolicLink(symlink, adoptionPath.getFileName());
    ObjectNode symlinkPlan = derivePlanV11();
    symlinkPlan.set(
        "adoptionPlan",
        JSON.createObjectNode()
            .put("file", symlink.toAbsolutePath().toString())
            .put("sha256", sha256(adoptionBytes)));
    Object loadedSymlinkPlan = loadPlan(writePlan("derive-v11-with-symlink.json", symlinkPlan));
    Method symlinkDeclarationAccessor = loadedSymlinkPlan.getClass().getDeclaredMethod("adoptionPlan");
    symlinkDeclarationAccessor.setAccessible(true);
    Object symlinkDeclaration = invoke(symlinkDeclarationAccessor, loadedSymlinkPlan);

    assertThatThrownBy(() -> invoke(readAdoptionPlan, null, symlinkDeclaration))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private void assertRejected(String label, Consumer<ObjectNode> change) throws Exception {
    assertRejected(label, sealPlan(), change);
  }

  private void assertRejected(
      String label, ObjectNode baseline, Consumer<ObjectNode> change) throws Exception {
    ObjectNode plan = baseline.deepCopy();
    change.accept(plan);
    Path planPath = writePlan("invalid-" + label.replace(' ', '-') + ".json", plan);

    assertThatThrownBy(() -> loadPlan(planPath))
        .as(label)
        .isInstanceOf(IllegalArgumentException.class);
  }

  private ObjectNode sealPlan() {
    ObjectNode plan = commonPlan("SEAL_SEMANTIC_HANDOFF");
    plan.set("currentCheckpoint", metadata(baseReference()));
    plan.set("reviewedCheckpoint", metadata(baseReference()));
    plan.set("retainedRecipe", fileDeclaration("retained-recipe.json"));
    plan.set("archiveInventory", fileDeclaration("archive-inventory.json"));
    plan.set(
        "correspondenceReview",
        JSON.createObjectNode()
            .put("runId", "a".repeat(64))
            .put("taskKey", "correspondence-review-task")
            .put("outcomeSha256", "b".repeat(64)));
    return plan;
  }

  private ObjectNode derivePlan() {
    ObjectNode plan = commonPlan("DERIVE_REVIEWED_BUSINESS_VIEW");
    plan.set("semanticHandoffCheckpoint", metadata(baseReference()));
    plan.put("verifyFullArchive", true);
    return plan;
  }

  @Test
  void sourceRecoveryPlanHasExplicitNewVersionAndCannotSealHistoricalInputs() throws Exception {
    ObjectNode plan = derivePlanV11();
    plan.put("schemaVersion", "ontology-refinement-plan-v13");
    assertThat(loadPlan(writePlan("source-recovery-v13.json", plan))).isNotNull();
    plan.put("schemaVersion", "ontology-refinement-plan-v14");
    assertThat(loadPlan(writePlan("source-recovery-compatible-v14.json", plan))).isNotNull();
    assertRejected("new-source-version-seal", sealPlan(),
        value -> value.put("schemaVersion", "ontology-refinement-plan-v13"));
  }

  private ObjectNode derivePlanV11() {
    ObjectNode plan = derivePlan();
    plan.put("schemaVersion", ADOPTION_PLAN_SCHEMA);
    plan.set("adoptionPlan", fileDeclaration("adoption-plan.json"));
    return plan;
  }

  private ObjectNode commonPlan(String profile) {
    ObjectNode plan =
        JSON.createObjectNode().put("schemaVersion", PLAN_SCHEMA).put("profile", profile);
    plan.putArray("tasks");
    return plan;
  }

  private ObjectNode fileDeclaration(String name) {
    return JSON.createObjectNode()
        .put("file", temporaryDirectory.resolve(name).toAbsolutePath().toString())
        .put("sha256", "c".repeat(64));
  }

  private Path writePlan(String name, ObjectNode plan) throws Exception {
    Path path = temporaryDirectory.resolve(name);
    Files.write(path, CANONICAL.encodeCanonical(plan).copyToByteArray());
    return path;
  }

  private static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private static ObjectNode metadata(ModulePublicationReference reference) {
    return OntologyPublicationSupport.metadataNode(reference);
  }

  private static ModulePublicationReference baseReference() {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse("analysis-run:" + "1".repeat(64)),
            AnalysisStepKey.REPOSITORY_KNOWLEDGE,
            6,
            "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + "2".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "3".repeat(64)),
        Sha256Digest.parse("4".repeat(64)));
  }

  private static ModulePublicationReference referenceAtWrongAddress() {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse("analysis-run:" + "1".repeat(64)),
            AnalysisStepKey.FLOW_INTERPRETATION,
            12,
            "ontology-single-recognizer"),
        ModuleArtifactRoot.parse("module-root:" + "2".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "3".repeat(64)),
        Sha256Digest.parse("4".repeat(64)));
  }

  private static ModulePublicationReference secondReference() {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(AnalysisRunId.parse("analysis-run:" + "5".repeat(64)),
            AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + "6".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "7".repeat(64)), Sha256Digest.parse("8".repeat(64)));
  }

  private static Object loadPlan(Path path) throws Exception {
    Class<?> planType = Class.forName(RUNTIME + "$SeparatedBusinessPlan");
    Method load = planType.getDeclaredMethod("load", Path.class);
    load.setAccessible(true);
    return invoke(load, null, path);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }
}
