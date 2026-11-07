package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** RED contracts for record-local correction identity and source/lock audit. */
class OntologyRecordCorrectionLoopTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String PLAN_ID = "ontology-refinement-plan-v3/config-v11";
  private static final Path R2_INPUT =
      Path.of(
          ".workspace/ontology-supplement-formal-integration-20261023/live/responses-r2/"
              + "formal-local-correction-other-in-sales-return-r2/input.json");
  private static final Path R2_RESPONSE =
      Path.of(
          ".workspace/ontology-supplement-formal-integration-20261023/live/responses-r2/"
              + "formal-local-correction-other-in-sales-return-r2/raw-answer.json");
  private static final Path R2_SALES_RETURN_OUT_INPUT =
      Path.of(
          ".workspace/ontology-supplement-formal-integration-20261023/live/responses-r2/"
              + "formal-local-correction-sales-return-sales-out-r2/input.json");
  private static final Path R2_SALES_RETURN_OUT_RESPONSE =
      Path.of(
          ".workspace/ontology-supplement-formal-integration-20261023/live/responses-r2/"
              + "formal-local-correction-sales-return-sales-out-r2/raw-answer.json");
  private static final Path R3_RESPONSE =
      Path.of(
          ".workspace/ontology-supplement-formal-integration-20261023/live/responses-r3/"
              + "formal-local-correction-other-in-sales-return-r3/raw-answer.json");
  private static final Path R3_CANONICAL =
      Path.of(
          ".workspace/ontology-supplement-formal-integration-20261023/frozen/"
              + "reviewed-supplement-model-r3-canonical-v1.json");
  @Test
  void r2OtherInSalesReturnAuditFindsTwoNestedNonexistentQuotesWithoutOwnerMutation()
      throws Exception {
    ObjectNode r2Input = readObject(R2_INPUT);
    ObjectNode r2Response = readObject(R2_RESPONSE);
    ObjectNode originalRecord = targetRecord(r2Input);
    ObjectNode lockedFieldPolicy = JSON.createObjectNode();
    lockedFieldPolicy.putArray("lockedPaths").add("/owners");

    // This historical R2 was permissive: owners was explicitly allowed and remains o270. The
    // corrected policy must not turn that unchanged owner into a mutation.
    assertThat(r2Input.path("patch").path("allowedFields").toString()).contains("owners");
    assertThat(textValues(r2Response.path("patch").path("owners"))).containsExactly("o270");
    assertThat(textValues(originalRecord.path("owners"))).containsExactly("o270");

    ObjectNode audit =
        invokeStatic(
            "audit",
            originalRecord,
            r2Input,
            r2Response,
            r2Input,
            lockedFieldPolicy);

    assertThat(audit.path("status").asText()).isEqualTo("REJECTED");
    assertThat(issuePaths(audit))
        .contains(
            "/issues/0/support/1/quote",
            "/patch/businessUnit/support/2/quote")
        .doesNotContain("/patch/owners");
  }

  @Test
  void laterPacketCannotBackfillSourceForAnEarlierResponse() throws Exception {
    ObjectNode oldInput = JSON.createObjectNode().put("taskKey", "old-input");
    oldInput
        .putArray("sourceBodies")
        .addObject()
        .put("bodyRef", "B")
        .put("text", "old text");
    oldInput
        .putArray("sourceUses")
        .addObject()
        .putArray("blocks")
        .addObject()
        .put("sourceKey", "S")
        .put("bodyRef", "B");

    ObjectNode futureInput = oldInput.deepCopy();
    ((ObjectNode) futureInput.path("sourceBodies").get(0)).put("text", "new text");
    ObjectNode response = JSON.createObjectNode().put("taskKey", "old-input");
    response.putObject("patch").putArray("support").addObject()
        .put("sourceKey", "S").put("quote", "new text");
    ObjectNode oldRecord = JSON.createObjectNode().put("key", "record").put("category", "objects");
    ObjectNode lockedFieldPolicy = JSON.createObjectNode();
    lockedFieldPolicy.putArray("lockedPaths");

    ObjectNode audit =
        invokeStatic(
            "audit", oldRecord, oldInput, response, futureInput, lockedFieldPolicy);

    assertThat(audit.path("status").asText()).isEqualTo("REJECTED");
    assertThat(issueCode(audit, "/patch/support/0/quote"))
        .isEqualTo("SOURCE_QUOTE_NOT_CONTIGUOUS");
  }

  @Test
  void r2SalesReturnSalesOutAuditRejectsTheActualOwnerMutation() throws Exception {
    ObjectNode r2Input = readObject(R2_SALES_RETURN_OUT_INPUT);
    ObjectNode r2Response = readObject(R2_SALES_RETURN_OUT_RESPONSE);
    ObjectNode currentPatchInput = readObject(R2_SALES_RETURN_OUT_INPUT);
    ObjectNode originalRecord = targetRecord(r2Input);
    ObjectNode lockedFieldPolicy = JSON.createObjectNode();
    lockedFieldPolicy.putArray("lockedPaths").add("/owners");

    assertThat(textValues(originalRecord.path("owners"))).containsExactly("o239", "o270");
    assertThat(textValues(r2Response.path("patch").path("owners"))).containsExactly("o239");

    ObjectNode audit =
        invokeStatic(
            "audit",
            originalRecord,
            r2Input,
            r2Response,
            currentPatchInput,
            lockedFieldPolicy);

    assertThat(issuePaths(audit)).contains("/patch/owners");
    assertThat(issueCode(audit, "/patch/owners")).isEqualTo("LOCKED_FIELD_MUTATION");
  }

  @Test
  void r3AuditAcceptsSourceAdmissibilityWithoutInferringBusinessCorrectness() throws Exception {
    ObjectNode r3Input = canonicalR3Input();
    ObjectNode r3Response = readObject(R3_RESPONSE);
    ObjectNode lockedFieldPolicy = JSON.createObjectNode();
    lockedFieldPolicy.putArray("lockedPaths").add("/owners");

    assertThat(r3Input.path("sourceBodies").isArray()).isTrue();
    assertThat(r3Input.path("sourceUses").isArray()).isTrue();
    for (JsonNode sourceUse : r3Input.path("sourceUses")) {
      assertThat(sourceUse.has("sourceKey")).isFalse();
      for (JsonNode block : sourceUse.path("blocks")) {
        assertThat(block.path("sourceKey").asText()).isNotBlank();
        assertThat(block.path("bodyRef").asText()).isNotBlank();
      }
    }

    ObjectNode audit =
        invokeStatic(
            "audit",
            targetRecord(r3Input),
            r3Input,
            r3Response,
            r3Input,
            lockedFieldPolicy);

    assertThat(audit.path("status").asText()).isEqualTo("ACCEPTED_FOR_REVIEW");
    assertThat(audit.path("issues").size()).isZero();
    assertThat(audit.path("businessCorrect").asBoolean(false))
        .as("source/shape admissibility must not become a business correctness claim")
        .isFalse();
  }

  @Test
  void auditRejectsLockedChildDeletionWhenTheAllowedParentIsReplaced() throws Exception {
    ObjectNode original = JSON.createObjectNode().put("key", "entity.order");
    original.putObject("businessUnit").put("symbol", "sales").put("name", "销售业务");
    ObjectNode input = JSON.createObjectNode().put("taskKey", "synthetic-patch");
    ObjectNode response = JSON.createObjectNode().put("taskKey", "synthetic-patch");
    ObjectNode replacement = response.putObject("patch").putObject("businessUnit");
    replacement.put("name", "采购业务");

    assertThat(original.at("/businessUnit/symbol").asText()).isEqualTo("sales");
    assertThat(replacement.at("/symbol").isMissingNode()).isTrue();

    ObjectNode audit =
        invokeStatic(
            "audit", original, input, response, input, lockPolicy("/businessUnit/symbol"));

    assertThat(audit.path("status").asText()).isEqualTo("REJECTED");
    assertThat(issueCode(audit, "/patch/businessUnit/symbol"))
        .isEqualTo("LOCKED_FIELD_MUTATION");
  }

  @Test
  void auditAllowsSiblingEditAndRetainsUnmentionedTopLevelLockedValue() throws Exception {
    ObjectNode original = JSON.createObjectNode().put("key", "entity.order");
    original.putArray("owners").add("owner.sales");
    original.putObject("businessUnit").put("symbol", "sales").put("name", "销售业务");
    ObjectNode input = JSON.createObjectNode().put("taskKey", "synthetic-patch");
    ObjectNode response = JSON.createObjectNode().put("taskKey", "synthetic-patch");
    response
        .putObject("patch")
        .putObject("businessUnit")
        .put("symbol", "sales")
        .put("name", "采购业务");

    ObjectNode audit =
        invokeStatic(
            "audit", original, input, response, input, lockPolicy("/owners", "/businessUnit/symbol"));

    assertThat(audit.path("status").asText()).isEqualTo("ACCEPTED_FOR_REVIEW");
    assertThat(audit.path("issues").size()).isZero();
  }

  @Test
  void auditComparesArraysUnderLockedChildAsWholeValues() throws Exception {
    ObjectNode original = JSON.createObjectNode().put("key", "entity.order");
    original
        .putObject("businessUnit")
        .putArray("owners")
        .add("owner.sales")
        .add("owner.finance");
    ObjectNode input = JSON.createObjectNode().put("taskKey", "synthetic-patch");
    ObjectNode response = JSON.createObjectNode().put("taskKey", "synthetic-patch");
    response
        .putObject("patch")
        .putObject("businessUnit")
        .putArray("owners")
        .add("owner.sales");

    ObjectNode audit =
        invokeStatic(
            "audit", original, input, response, input, lockPolicy("/businessUnit/owners"));

    assertThat(audit.path("status").asText()).isEqualTo("REJECTED");
    assertThat(issueCode(audit, "/patch/businessUnit/owners"))
        .isEqualTo("LOCKED_FIELD_MUTATION");
  }

  @Test
  void syntheticV1AuditRejectsArrayIndexLockedFieldMutation() throws Exception {
    // Synthetic v1 compatibility fixture; this is not an actual R2/R3 model error.
    ObjectNode original = JSON.createObjectNode().put("key", "synthetic.record");
    original.putArray("properties").addObject().put("name", "correct");
    ObjectNode input = JSON.createObjectNode().put("taskKey", "synthetic-v1-array-lock");
    ObjectNode response = JSON.createObjectNode().put("taskKey", "synthetic-v1-array-lock");
    response.putObject("patch").putArray("properties").addObject().put("name", "wrong");

    ObjectNode audit =
        invokeStatic(
            "audit", original, input, response, input, lockPolicy("/properties/0/name"));

    assertThat(audit.path("status").asText()).isEqualTo("REJECTED");
    assertThat(issuePaths(audit)).contains("/patch/properties/0/name");
    assertThat(issueCode(audit, "/patch/properties/0/name"))
        .isEqualTo("LOCKED_FIELD_MUTATION");
  }

  @Test
  void syntheticV1ArrayIndexLockLookupMatchesJacksonAtCompatibility() {
    ObjectNode original = JSON.createObjectNode();
    original.putArray("properties")
        .addObject()
        .put("name", "original-first");
    original.withArray("properties")
        .addObject()
        .put("name", "original-second");
    ObjectNode after = original.deepCopy();
    ((ObjectNode) after.path("properties").get(0)).put("name", "changed-first");
    ((ObjectNode) after.path("properties").get(1)).put("name", "changed-second");

    for (String pointer :
        List.of(
            "/properties/0/name",
            "/properties/00/name",
            "/properties/01/name",
            "/properties/2147483648/name")) {
      boolean expectedChanged = !original.at(pointer).equals(after.at(pointer));
      boolean actualChanged =
          !OntologyRecordCorrectionPolicy
              .lockedValueDifferencePaths(original, after, List.of(pointer))
              .isEmpty();

      assertThat(actualChanged)
          .as("v1 array-index lock lookup for pointer %s", pointer)
          .isEqualTo(expectedChanged);
    }
  }

  @Test
  void syntheticV1ObjectChildLocksRemainJacksonCompatibleAcrossSharedComparisons() {
    ObjectNode original = JSON.createObjectNode();
    original
        .putObject("identity")
        .put("*", "before-star")
        .put("a~2b", "before-tilde")
        .put("", "before-empty");
    ObjectNode after = original.deepCopy();
    ObjectNode afterIdentity = (ObjectNode) after.path("identity");
    afterIdentity.put("*", "after-star");
    afterIdentity.put("a~2b", "after-tilde");
    afterIdentity.put("", "after-empty");

    ObjectNode topLevelPatchReplacingIdentity = JSON.createObjectNode();
    topLevelPatchReplacingIdentity.set("identity", afterIdentity.deepCopy());

    List<String> pointers = List.of("/identity/*", "/identity/a~2b", "/identity/");
    List<String> beforeValues = List.of("before-star", "before-tilde", "before-empty");
    List<String> afterValues = List.of("after-star", "after-tilde", "after-empty");
    for (int index = 0; index < pointers.size(); index++) {
      String pointer = pointers.get(index);
      JsonNode before = original.at(pointer);
      JsonNode changed = after.at(pointer);

      assertThat(before.isMissingNode()).as("before value for %s", pointer).isFalse();
      assertThat(changed.isMissingNode()).as("after value for %s", pointer).isFalse();
      assertThat(before.asText()).isEqualTo(beforeValues.get(index));
      assertThat(changed.asText()).isEqualTo(afterValues.get(index));
      assertThat(before).as("Jackson values for %s must differ", pointer).isNotEqualTo(changed);
      assertThat(
              OntologyRecordCorrectionPolicy.lockedValueDifferencePaths(
                  original, after, List.of(pointer)))
          .containsExactly(pointer);
      assertThat(
              OntologyRecordCorrectionPolicy.lockedMutationPaths(
                  original, topLevelPatchReplacingIdentity, List.of(pointer)))
          .containsExactly(pointer);
    }
  }

  @Test
  void recordIdentityIgnoresTaskKeyAndRoundRenaming() throws Exception {
    ObjectNode original = targetRecord(readObject(R2_INPUT));
    ObjectNode firstTask = readObject(R2_INPUT);
    ObjectNode secondTask = firstTask.deepCopy();
    firstTask.put("taskKey", "formal-local-correction-other-in-sales-return-r2");
    ((ObjectNode) firstTask.path("patch")).put("round", 2);
    secondTask.put("taskKey", "formal-local-correction-other-in-sales-return-r3-renamed");
    ((ObjectNode) secondTask.path("patch")).put("round", 3);

    String first = invokeString("recordIdentity", original, firstTask);
    String second = invokeString("recordIdentity", original, secondTask);

    assertThat(first).isNotBlank().isEqualTo(second);
  }

  @Test
  void persistedSharedBudgetKeepsTheExistingFourHundredAndSixLimits() throws Exception {
    Path journal = Files.createTempDirectory("ontology-record-loop-budget-");
    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(journal, runId("record-loop-budget"), "ontology-refinement");
    String planId = PLAN_ID;

    for (int attempt = 1; attempt <= 3; attempt++) {
      store.reserveOntologyRefinementStart(
          planId, sha256("record-supp-sr-state-base-attempt-" + attempt), 400, 6);
    }

    ObjectNode budget = store.ontologyRefinementBudget(planId);
    assertThat(budget.path("maxStarts").asInt()).isEqualTo(400);
    assertThat(budget.path("maxConcurrency").asInt()).isEqualTo(6);
    assertThat(budget.path("usedStarts").asInt()).isEqualTo(3);
    assertThat(budget.path("inFlight").asInt()).isEqualTo(3);
  }

  private static ObjectNode invokeStatic(String name, Object... arguments) throws Exception {
    Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop");
    Method selected =
        List.of(type.getDeclaredMethods()).stream()
            .filter(method -> method.getName().equals(name))
            .filter(method -> method.getParameterCount() == arguments.length)
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "missing proposed record-loop API: " + name + "/" + arguments.length));
    selected.setAccessible(true);
    try {
      Object value = selected.invoke(null, arguments);
      assertThat(value).isInstanceOf(ObjectNode.class);
      return (ObjectNode) value;
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("record-loop API failed", cause);
    }
  }

  private static String invokeString(String name, Object... arguments) throws Exception {
    Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop");
    Method selected =
        List.of(type.getDeclaredMethods()).stream()
            .filter(method -> method.getName().equals(name))
            .filter(method -> method.getParameterCount() == arguments.length)
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "missing proposed record-loop API: " + name + "/" + arguments.length));
    selected.setAccessible(true);
    Object value = selected.invoke(null, arguments);
    assertThat(value).isInstanceOf(String.class);
    return (String) value;
  }

  private static List<String> issuePaths(ObjectNode audit) {
    List<String> paths = new ArrayList<>();
    audit.path("issues")
        .forEach(issue -> paths.add(issue.path("path").asText()));
    return paths;
  }

  private static List<String> textValues(JsonNode array) {
    List<String> values = new ArrayList<>();
    array.forEach(value -> values.add(value.asText()));
    return values;
  }

  private static String issueCode(ObjectNode audit, String path) {
    for (JsonNode issue : audit.path("issues")) {
      if (path.equals(issue.path("path").asText())) return issue.path("code").asText();
    }
    return "";
  }

  private static ObjectNode lockPolicy(String... paths) {
    ObjectNode policy = JSON.createObjectNode();
    for (String path : paths) {
      policy.withArray("lockedPaths").add(path);
    }
    return policy;
  }

  private static ObjectNode targetRecord(ObjectNode input) {
    String targetKey = input.path("patch").path("targetKey").asText();
    if (targetKey.isBlank()) throw new AssertionError("saved patch targetKey is missing");
    for (JsonNode candidate : input.path("candidates")) {
      if (targetKey.equals(candidate.path("key").asText())) {
        return (ObjectNode) candidate.path("record").deepCopy();
      }
    }
    throw new AssertionError("saved candidate " + targetKey + " is missing");
  }

  private static ObjectNode canonicalR3Input() throws IOException {
    ObjectNode canonical = readObject(R3_CANONICAL);
    for (JsonNode reading : canonical.path("readings")) {
      if ("formal-local-correction-other-in-sales-return-r3"
          .equals(reading.path("metadata").path("frozenTask").path("taskKey").asText())) {
        return decodeInput((ObjectNode) reading);
      }
    }
    throw new AssertionError("saved R3 canonical reading is missing");
  }

  private static ObjectNode decodeInput(ObjectNode envelope) throws IOException {
    String encoded = envelope.path("request").path("inputBase64").asText();
    if (encoded.isBlank()) encoded = envelope.path("inputBase64").asText();
    if (encoded.isBlank()) throw new AssertionError("saved request has no inputBase64");
    return (ObjectNode) JSON.readTree(Base64.getDecoder().decode(encoded)).deepCopy();
  }

  private static ObjectNode readObject(Path path) throws IOException {
    return (ObjectNode) JSON.readTree(Files.readAllBytes(path));
  }

  private static AnalysisRunId runId(String seed) {
    return new AnalysisRunId("analysis-run:" + sha256(seed));
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
