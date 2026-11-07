package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Direct closed-wire checks for plan-v9; these do not load a CLI configuration or checkpoint. */
class OntologyProtectedV18PlanWireTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> PLAN_FIELDS =
      Set.of(
          "schemaVersion",
          "planId",
          "baseCatalogCheckpoint",
          "scope",
          "budget",
          "privateImport",
          "historicalReplay",
          "reviewedSupplement",
          "recordCorrectionPolicy",
          "businessViewRecipe",
          "tasks",
          "protectedByTargetCorrection",
          "nativeRelationAdoptions");

  @Test
  void acceptsPlanV9WhenExactlyOneNewFileReferenceIsPresent() throws Exception {
    ObjectNode protectedPlan = validPlanV9();
    protectedPlan.set("protectedByTargetCorrection", fileReference("protected-policy.json", "a"));
    assertThat(fieldNames(protectedPlan)).containsExactlyInAnyOrderElementsOf(PLAN_FIELDS);
    validate(protectedPlan);

    ObjectNode adoptionPlan = validPlanV9();
    adoptionPlan.set("nativeRelationAdoptions", fileReference("native-adoptions.json", "b"));
    assertThat(fieldNames(adoptionPlan)).containsExactlyInAnyOrderElementsOf(PLAN_FIELDS);
    validate(adoptionPlan);
  }

  @Test
  void rejectsPlanV9WithBothOrNeitherReferenceExtraFieldsOrTasks() throws Exception {
    ObjectNode bothReferences = validPlanV9();
    bothReferences.set(
        "protectedByTargetCorrection", fileReference("protected-policy.json", "a"));
    bothReferences.set("nativeRelationAdoptions", fileReference("native-adoptions.json", "b"));
    assertRejected(bothReferences);

    assertRejected(validPlanV9());

    ObjectNode extraField = validPlanV9();
    extraField.set(
        "protectedByTargetCorrection", fileReference("protected-policy.json", "a"));
    extraField.set("unregisteredExtension", JSON.createObjectNode());
    assertRejected(extraField);

    ObjectNode nonemptyTasks = validPlanV9();
    nonemptyTasks.set(
        "protectedByTargetCorrection", fileReference("protected-policy.json", "a"));
    nonemptyTasks.putArray("tasks").addObject();
    assertRejected(nonemptyTasks);
  }

  private static ObjectNode validPlanV9() throws Exception {
    ArrayNode taskRefs = JSON.createArrayNode().add("neutral-scoped-task");
    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", "ontology-refinement-plan-v9");
    plan.put("planId", "neutral-plan-v9-wire-contract");
    plan.set("baseCatalogCheckpoint", v8ModuleReference());
    ObjectNode scope = plan.putObject("scope");
    scope.put("fingerprint", sha256(CANONICAL.encodeCanonical(taskRefs).copyToByteArray()));
    scope.set("taskRefs", taskRefs);
    plan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
    plan.putNull("privateImport");
    plan.putNull("historicalReplay");
    plan.putNull("reviewedSupplement");
    plan.putNull("recordCorrectionPolicy");
    plan.putNull("businessViewRecipe");
    plan.putArray("tasks");
    plan.putNull("protectedByTargetCorrection");
    plan.putNull("nativeRelationAdoptions");
    return plan;
  }

  private static ObjectNode v8ModuleReference() {
    ObjectNode reference = JSON.createObjectNode();
    reference
        .putObject("address")
        .put("runId", "analysis-run:" + "0".repeat(64))
        .put("analysisStepKey", "repository-knowledge")
        .put("moduleNumber", 6)
        .put("moduleKey", "ontology-catalog-publisher");
    reference.put("moduleArtifactRoot", "module-root:" + "1".repeat(64));
    reference.put("moduleReceiptId", "module-receipt:" + "2".repeat(64));
    reference.put("moduleReceiptSha256", "3".repeat(64));
    return reference;
  }

  private static ObjectNode fileReference(String path, String hashDigit) {
    return JSON.createObjectNode()
        .put("path", path)
        .put("sha256", hashDigit.repeat(64));
  }

  private static Set<String> fieldNames(ObjectNode value) {
    java.util.LinkedHashSet<String> fields = new java.util.LinkedHashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static void validate(ObjectNode plan) throws Exception {
    Method validator = validatorMethod();
    try {
      validator.invoke(null, plan);
    } catch (InvocationTargetException failure) {
      throw new AssertionError(
          "validateRefinementPlanWire rejected the closed plan-v9 contract", failure.getCause());
    }
  }

  private static void assertRejected(ObjectNode plan) throws Exception {
    Method validator = validatorMethod();
    assertThatThrownBy(() -> validator.invoke(null, plan))
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static Method validatorMethod() throws Exception {
    Method validator =
        Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime")
            .getDeclaredMethod("validateRefinementPlanWire", ObjectNode.class);
    validator.setAccessible(true);
    return validator;
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
