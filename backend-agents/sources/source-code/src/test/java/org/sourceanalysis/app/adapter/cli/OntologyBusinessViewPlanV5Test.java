package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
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

/**
 * Direct plan-wire tests for the private business-view branch; public request versions stay fixed.
 */
class OntologyBusinessViewPlanV5Test {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";

  @TempDir Path temporaryDirectory;

  @Test
  void emptyV5PlanLoadsItsDigestedBusinessViewRecipeAsASeparateBranch() throws Exception {
    Path recipe = temporaryDirectory.resolve("business-view-recipe.json");
    ObjectNode recipeWire =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-business-view-import-recipe-v1")
            .put("fixture", "source and parent are validated by the physical importer");
    byte[] recipeBytes = CANONICAL.encodeCanonical(recipeWire).copyToByteArray();
    Files.write(recipe, recipeBytes);
    Path planPath = temporaryDirectory.resolve("business-view-plan-v5.json");
    ObjectNode planWire = plan("ontology-refinement-plan-v5", recipe, sha256(recipeBytes), null);
    Files.write(planPath, CANONICAL.encodeCanonical(planWire).copyToByteArray());

    Object loaded = loadPlan(planPath);

    assertThat(callAccessor(loaded, "isReviewedScopedBusinessView")).isEqualTo(Boolean.TRUE);
    assertThat(callAccessor(loaded, "document")).isEqualTo(planWire);
    Object recipeReference = callAccessor(loaded, "businessViewRecipe");
    assertThat(callAccessor(recipeReference, "path")).isEqualTo(recipe.toRealPath());
    assertThat(callAccessor(recipeReference, "sha256")).isEqualTo(sha256(recipeBytes));
    assertThat(planWire.path("tasks")).isEmpty();
    assertThat(planWire.path("privateImport").isNull()).isTrue();
    assertThat(planWire.path("historicalReplay").isNull()).isTrue();
    assertThat(planWire.path("reviewedSupplement").isNull()).isTrue();
  }

  @Test
  void v4ScopedPlanStillRejectsPrivateImportAtThePreparationBoundary() throws Exception {
    Path privateImport = temporaryDirectory.resolve("legacy-private-import.json");
    byte[] privateBytes =
        CANONICAL.encodeCanonical(JSON.createObjectNode().put("legacy", true)).copyToByteArray();
    Files.write(privateImport, privateBytes);
    Path planPath = temporaryDirectory.resolve("legacy-v4-plan.json");
    ObjectNode planWire =
        plan(
            "ontology-refinement-plan-v4",
            null,
            null,
            fileReference(privateImport, sha256(privateBytes)));
    Files.write(planPath, CANONICAL.encodeCanonical(planWire).copyToByteArray());
    Object loaded = loadPlan(planPath);

    assertThat(callAccessor(loaded, "isScopedBusinessView")).isEqualTo(Boolean.TRUE);
    Class<?> runtime = Class.forName(RUNTIME);
    Class<?> configuration = Class.forName(RUNTIME + "$Configuration");
    Class<?> stores = Class.forName(RUNTIME + "$OpenedStores");
    Method prepare =
        runtime.getDeclaredMethod(
            "prepareScopedRefinement", configuration, stores, loaded.getClass());
    prepare.setAccessible(true);

    assertThatThrownBy(() -> invoke(prepare, null, null, null, loaded))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private ObjectNode plan(
      String schema, Path businessViewRecipe, String recipeSha256, ObjectNode privateImport)
      throws Exception {
    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", schema);
    plan.put("planId", "synthetic-business-view-zero-task");
    plan.set("baseCatalogCheckpoint", OntologyPublicationSupport.metadataNode(baseReference()));
    ArrayNode refs = JSON.createArrayNode().add("synthetic-parent-task");
    ObjectNode scope = plan.putObject("scope");
    scope.put("fingerprint", sha256(CANONICAL.encodeCanonical(refs).copyToByteArray()));
    scope.set("taskRefs", refs);
    plan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
    if (privateImport == null) plan.putNull("privateImport");
    else plan.set("privateImport", privateImport);
    plan.putNull("historicalReplay");
    plan.putNull("reviewedSupplement");
    plan.putNull("recordCorrectionPolicy");
    if (businessViewRecipe != null) {
      plan.set("businessViewRecipe", fileReference(businessViewRecipe, recipeSha256));
    }
    plan.putArray("tasks");
    return plan;
  }

  private static ObjectNode fileReference(Path path, String sha256) {
    return JSON.createObjectNode()
        .put("path", path.toAbsolutePath().toString())
        .put("sha256", sha256);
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

  private static Object loadPlan(Path path) throws Exception {
    Class<?> planType = Class.forName(RUNTIME + "$RefinementPlan");
    Method load = planType.getDeclaredMethod("load", Path.class);
    load.setAccessible(true);
    return invoke(load, null, path);
  }

  private static Object callAccessor(Object target, String name) throws Exception {
    Method method = target.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, target);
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

  private static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }
}
