package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Current-policy decoding is structural and never authenticates a publication or starts a job. */
class OntologyCurrentRecordCorrectionPolicyTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String VERSION = "ontology-record-correction-policy-v5";
  private static final String BASIS = "frozen-source-basis";
  private static final String ORIGINAL_TASK = "original-build";
  private static final String ORIGINAL_PATH = "/byTarget/slot-1/records/links/2";
  private static final String CURRENT_ID = "current:one-relation";
  private static final String ORIGINAL_HASH = "1".repeat(64);
  private static final String RETAINED_HASH = "2".repeat(64);
  private static final String VIEW_HASH = "3".repeat(64);

  @Test
  void decodesOneExplicitThirdRoundAgainstTheFullCurrentRecordWhileKeepingOriginalIdentity() {
    ObjectNode wire = wire();
    Object policy = reopen(wire);

    assertThat(call(policy, "sourceBasisKey")).isEqualTo(BASIS);
    Object origin = call(policy, "originAnchor");
    assertThat(call(origin, "originalPreimageSha256")).isEqualTo(ORIGINAL_HASH);
    assertThat(call(origin, "stableIdentity")).isEqualTo(stableIdentity(ORIGINAL_HASH));
    Object baseline = call(policy, "currentBaseline");
    Object before = call(baseline, "currentEditBefore");
    assertThat(call(before, "recordSha256")).isEqualTo(currentHash(wire));
    assertThat(call(before, "recordSha256")).isNotEqualTo(ORIGINAL_HASH).isNotEqualTo(VIEW_HASH);
    Object recipe = call(policy, "nextRecipe");
    assertThat(call(recipe, "round")).isEqualTo(3);
    assertThat(((ObjectNode) call(recipe, "taskTemplate")).path("preimageSha256").asText())
        .isEqualTo(currentHash(wire));
    assertThat((ObjectNode) call(policy, "toJson")).isEqualTo(wire);
    // Two retained historical claims are not a parsed dispatch capability.
    assertThat((List<?>) call(policy, "historicalAttempts")).hasSize(2);
  }

  @Test
  void allExposedJsonAndCollectionsAreDefensiveCopies() {
    ObjectNode input = wire();
    Object policy = reopen(input);
    ObjectNode original = input.deepCopy();
    input.removeAll();
    Object baseline = call(policy, "currentBaseline");
    Object before = call(baseline, "currentEditBefore");
    ((ObjectNode) call(before, "record")).put("meaning", "injected");
    ((ObjectNode) call(call(policy, "originAnchor"), "originalBuildReceipt")).removeAll();
    ((ObjectNode) call(call(policy, "nextRecipe"), "taskTemplate")).removeAll();
    ((ObjectNode) call(call(policy, "nextRecipe"), "actualInput")).removeAll();
    ((ObjectNode) call(call(policy, "nextRecipe"), "sourceMap")).removeAll();
    Object permission = call(policy, "permissions");
    List<?> candidates = (List<?>) call(permission, "currentObjectCandidates");
    ((ObjectNode) call(candidates.get(0), "record")).removeAll();
    ((ObjectNode) call(policy, "toJson")).removeAll();

    assertThat((ObjectNode) call(policy, "toJson")).isEqualTo(original);
    assertThat(((ObjectNode) call(before, "record")).path("meaning").asText())
        .isEqualTo("current meaning");
    assertThatThrownBy(candidates::clear).isInstanceOf(UnsupportedOperationException.class);
    List<?> allowed = (List<?>) call(permission, "allowedPatchFields");
    assertThatThrownBy(allowed::clear).isInstanceOf(UnsupportedOperationException.class);
    List<?> history = (List<?>) call(policy, "historicalAttempts");
    assertThatThrownBy(history::clear).isInstanceOf(UnsupportedOperationException.class);
    List<?> witnesses = (List<?>) call(baseline, "forwardWitnesses");
    assertThatThrownBy(witnesses::clear).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void refusesCurrentHashSubstitutedForTheOriginalStableIdentityOrReceipt() {
    rejects(wire -> origin(wire).put("stableIdentity", stableIdentity(currentHash(wire))));
    rejects(wire -> origin(wire).put("originalPreimageSha256", currentHash(wire)));
    rejects(wire -> receipt(wire).put("rawRecordSha256", currentHash(wire)));
    rejects(wire -> receipt(wire).put("taskKey", "different-build"));
    rejects(wire -> receipt(wire).put("recordPath", "/byTarget/other/records/links/2"));
  }

  @Test
  void refusesOriginalOrPublicPreimageAndAChangedOrDuplicateCurrentCandidate() {
    rejects(wire -> task(wire).put("preimageSha256", ORIGINAL_HASH));
    rejects(wire -> task(wire).put("preimageSha256", VIEW_HASH));
    rejects(wire -> currentBefore(wire).put("recordSha256", ORIGINAL_HASH));
    rejects(wire -> candidate(wire).withObject("record").put("meaning", "stale"));
    rejects(wire -> task(wire).withArray("candidateMenu").add(candidate(wire).deepCopy()));
    rejects(wire -> task(wire).put("targetKey", "different-current-record"));
    rejects(wire -> task(wire).put("targetKind", "relations"));
  }

  @Test
  void requiresTheCurrentFullRelationsIdentityAndExactTargetDefinition() {
    rejects(wire -> replaceCurrent(wire, record -> record.put("kind", "links")));
    rejects(wire -> replaceCurrent(wire, record -> record.remove("id")));
    rejects(wire -> replaceCurrent(wire, record -> record.remove("key")));
    rejects(wire -> replaceCurrent(wire, record -> record.put("key", "original-native-key")));
    rejects(wire -> baseline(wire).withObject("targetDefinition").put("category", "links"));
    rejects(wire -> baseline(wire).withObject("targetDefinition").put("recordId", "other"));
  }

  @Test
  void rejectsUnknownFieldsAtEveryClosedPolicyBoundary() {
    for (String pointer : List.of("", "/sourceBasis", "/originAnchor",
        "/originAnchor/originalBuildReceipt", "/currentBaseline",
        "/currentBaseline/retainedNativeBefore", "/currentBaseline/currentEditBefore",
        "/currentBaseline/viewBefore", "/currentBaseline/targetDefinition",
        "/currentBaseline/forwardWitnesses/0", "/currentBaseline/forwardWitnesses/0/reference",
        "/permissions", "/permissions/currentObjectCandidates/0", "/nextRecipe",
        "/nextRecipe/requiredSourceBlocks/0", "/historicalAttempts/0",
        "/historicalAttempts/0/policyReference")) {
      rejects(wire -> ((ObjectNode) wire.at(pointer)).put("verified", true));
    }
  }

  @Test
  void requiresStrictPrimitiveTypesAndCompleteAddressedReferences() {
    rejects(wire -> wire.withObject("sourceBasis").put("sourceBasisKey", 9));
    rejects(wire -> origin(wire).put("originalTaskKey", 9));
    rejects(wire -> next(wire).put("round", "3"));
    rejects(wire -> permission(wire).putArray("editableConnectionIndices").add("0"));
    rejects(wire -> baseline(wire).withObject("viewBefore").remove("checkpoint"));
    rejects(wire -> baseline(wire).withObject("viewBefore").put("fileName", "../catalog.json"));
    rejects(wire -> baseline(wire).withObject("viewBefore").put("recordSha256", "invalid"));
    rejects(wire -> baseline(wire).withArray("forwardWitnesses").removeAll());
    rejects(wire -> baseline(wire).withArray("forwardWitnesses").get(0)
        .withObject("reference").put("recordPath", "not-a-pointer"));
  }

  @Test
  void keepsFinitePermissionsAndCurrentObjectCandidatesBound() {
    rejects(wire -> permission(wire).withArray("allowedPatchFields").add("support"));
    rejects(wire -> permission(wire).withArray("allowedPatchFields").add("arbitraryJsonPatch"));
    rejects(wire -> permission(wire).withArray("allowedPatchFields").add("meaning"));
    rejects(wire -> permission(wire).putArray("namedErrors"));
    rejects(wire -> task(wire).putArray("allowedFields").add("name"));
    rejects(wire -> next(wire).putArray("namedErrors").add("different-problem"));
    rejects(wire -> permission(wire).withArray("currentObjectCandidates")
        .add(permission(wire).path("currentObjectCandidates").get(0).deepCopy()));
    rejects(wire -> permission(wire).withArray("currentObjectCandidates").get(0)
        .withObject("record").put("name", "drift"));
  }

  @Test
  void locksResolveAgainstTheCurrentRecordAndCannotTraverseArraysOrReplaceWholeLockedFields() {
    rejects(wire -> permission(wire).withArray("lockedFields").add("/meaning"));
    rejects(wire -> permission(wire).withArray("lockedFields").add("/missing"));
    rejects(wire -> permission(wire).withArray("lockedFields").add("/connections/0/from"));
    rejects(wire -> permission(wire).withArray("lockedFields").add("/connections/*"));
    rejects(wire -> permission(wire).withArray("lockedFields").add("/meaning/bad~2escape"));
    rejects(wire -> permission(wire).withArray("lockedFields").add("/sourceReview/missing"));
  }

  @Test
  void acceptsAnExistingCurrentObjectChildLockUnderAnAllowedReplacement() {
    ObjectNode wire = wire();
    replaceCurrent(wire, record -> record.putObject("meaning")
        .put("explanation", "current meaning").put("qualifier", "retained current qualifier"));
    permission(wire).withArray("lockedFields").add("/meaning/qualifier");

    Object policy = reopen(wire);

    assertThat(call(call(policy, "permissions"), "lockedFields"))
        .isEqualTo(List.of("/sourceReview", "/support", "/meaning/qualifier"));
  }

  @Test
  void connectionSlotsMustBeUniqueOrderedPresentAndIdenticalInTheTask() {
    rejects(wire -> permission(wire).putArray("editableConnectionIndices").add(0).add(0));
    rejects(wire -> permission(wire).putArray("editableConnectionIndices").add(1).add(0));
    rejects(wire -> permission(wire).putArray("editableConnectionIndices").add(2));
    rejects(wire -> permission(wire).putArray("editableConnectionIndices").add(-1));
    rejects(wire -> permission(wire).putArray("editableConnectionIndices"));
    rejects(wire -> task(wire).putArray("editableConnectionIndices").add(1));
  }

  @Test
  void preservesHistoricalContractFamiliesWithoutInferringAContinuousNextRecipe() {
    ObjectNode noHistory = wire();
    noHistory.putArray("historicalAttempts");
    assertThat(call(call(reopen(noHistory), "nextRecipe"), "round")).isEqualTo(3);
    ObjectNode previousCurrent = wire();
    ObjectNode attempt = (ObjectNode) previousCurrent.path("historicalAttempts").get(1);
    attempt.put("policyVersion", VERSION);
    attempt.put("materialVersion", "ontology-refinement-material-v4");
    attempt.put("responseVersion", "ontology-refinement-response-v4");
    assertThat((List<?>) call(reopen(previousCurrent), "historicalAttempts")).hasSize(2);
    rejects(wire -> next(wire).put("round", 4));
    rejects(wire -> next(wire).put("round", 0));
    rejects(wire -> ((ObjectNode) wire.path("historicalAttempts").get(0))
        .put("materialVersion", "ontology-refinement-material-v4"));
    rejects(wire -> ((ObjectNode) wire.path("historicalAttempts").get(0))
        .put("responseVersion", "ontology-refinement-response-v4"));
    rejects(wire -> wire.withArray("historicalAttempts")
        .add(wire.path("historicalAttempts").get(0).deepCopy()));
  }

  @Test
  void requiresEachRecipeSourceBlockToBeSelectedAndRegistered() {
    rejects(wire -> task(wire).putArray("sourceMenu"));
    rejects(wire -> next(wire).withObject("sourceMap").putArray("readingBlocks"));
    rejects(wire -> next(wire).putArray("requiredSourceBlocks"));
    rejects(wire -> next(wire).withArray("requiredSourceBlocks")
        .add(next(wire).path("requiredSourceBlocks").get(0).deepCopy()));
  }

  @Test
  void legacyEntryPointsRejectV5AndCurrentEntryPointRejectsOldVersions() {
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(wire()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenProtectedV3(wire()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenProtectedV4(wire()))
        .isInstanceOf(IllegalArgumentException.class);
    rejects(wire -> wire.put("schemaVersion", "ontology-record-correction-policy-v4"));
  }

  private static void rejects(Consumer<ObjectNode> mutation) {
    ObjectNode value = wire();
    mutation.accept(value);
    assertThatThrownBy(() -> reopen(value)).isInstanceOf(IllegalArgumentException.class);
  }

  private static void replaceCurrent(ObjectNode wire, Consumer<ObjectNode> mutation) {
    mutation.accept(currentRecord(wire));
    String hash = digest(currentRecord(wire));
    currentBefore(wire).put("recordSha256", hash);
    task(wire).put("preimageSha256", hash);
    candidate(wire).set("record", currentRecord(wire).deepCopy());
  }

  private static Object reopen(ObjectNode wire) {
    try {
      Method method = OntologyRecordCorrectionPolicy.class.getMethod("reopenCurrent", ObjectNode.class);
      return invoke(method, null, wire);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("current-baseline policy decoder is missing", missing);
    }
  }

  private static Object call(Object receiver, String name) {
    try {
      return invoke(receiver.getClass().getMethod(name), receiver);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("current-policy typed member is missing: " + name, missing);
    }
  }

  private static Object invoke(Method method, Object receiver, Object... arguments) {
    try {
      return method.invoke(receiver, arguments);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(failure);
    }
  }

  private static ObjectNode wire() {
    ObjectNode wire = JSON.objectNode().put("schemaVersion", VERSION);
    wire.putObject("sourceBasis").put("sourceBasisKey", BASIS);
    ObjectNode origin = wire.putObject("originAnchor");
    origin.put("stableIdentity", stableIdentity(ORIGINAL_HASH));
    origin.put("originalTaskKey", ORIGINAL_TASK).put("category", "links");
    origin.putNull("recordKey").put("recordPath", ORIGINAL_PATH);
    origin.put("originalPreimageSha256", ORIGINAL_HASH);
    ObjectNode receipt = origin.putObject("originalBuildReceipt");
    receipt.set("priorV8Checkpoint", checkpoint());
    receipt.put("priorRunId", "analysis-run:" + "4".repeat(64));
    receipt.put("taskKey", ORIGINAL_TASK).put("startedSha256", "5".repeat(64));
    receipt.put("inputFingerprint", "6".repeat(64)).put("outcomeSha256", "7".repeat(64));
    receipt.put("rawSha256", "8".repeat(64)).put("targetSlot", "slot-1");
    receipt.put("recordPath", ORIGINAL_PATH).put("originKind", "ISOLATED_GENERATED");
    receipt.put("isolationReason", "UNRESOLVED_ENDPOINT").put("rawRecordSha256", ORIGINAL_HASH);
    receipt.put("isolatedRecordSha256", "9".repeat(64));

    ObjectNode baseline = wire.putObject("currentBaseline");
    baseline.set("retainedNativeBefore", reference("/ontology/links/2", RETAINED_HASH));
    ObjectNode record = JSON.objectNode().put("kind", "relations").put("id", CURRENT_ID);
    record.put("key", CURRENT_ID).put("name", "relation").put("meaning", "current meaning");
    record.put("from", "current:object-a").put("to", "current:object-b");
    record.putObject("sourceReview").put("status", "SOURCE_REVIEWED");
    record.putArray("support");
    ArrayNode connections = record.putArray("connections");
    connections.addObject().put("from", "current:object-a").put("to", "current:object-b");
    connections.addObject().put("from", "current:object-b").put("to", "current:object-a");
    ObjectNode before = baseline.putObject("currentEditBefore");
    before.set("record", record);
    before.put("recordSha256", digest(record));
    baseline.set("viewBefore", reference("/ontology/relations/0", VIEW_HASH));
    baseline.putObject("targetDefinition").put("category", "relations").put("recordId", CURRENT_ID);
    ObjectNode witness = baseline.putArray("forwardWitnesses").addObject();
    witness.put("kind", "REGISTERED_ENDPOINT_PROJECTION");
    witness.set("reference", reference("/adoptions/0", "a".repeat(64)));
    witness.put("beforeSha256", RETAINED_HASH).put("afterSha256", digest(record));

    ObjectNode permission = wire.putObject("permissions");
    permission.putArray("namedErrors").add("EXPLAIN_CURRENT_MEANING");
    permission.putArray("allowedPatchFields").add("meaning").add("connections");
    permission.putArray("lockedFields").add("/sourceReview").add("/support");
    permission.putArray("editableConnectionIndices").add(0);
    ObjectNode objectRecord = JSON.objectNode().put("kind", "objects");
    objectRecord.put("id", "current:object-a").put("key", "current:object-a").put("name", "object");
    ObjectNode objectCandidate = permission.putArray("currentObjectCandidates").addObject();
    objectCandidate.put("key", "current:object-a").put("recordSha256", digest(objectRecord));
    objectCandidate.set("record", objectRecord);

    ObjectNode recipe = wire.putObject("nextRecipe").put("round", 3);
    ObjectNode task = recipe.putObject("taskTemplate").put("kind", "PATCH");
    task.put("targetKind", "links").put("targetKey", CURRENT_ID).put("preimageSha256", digest(record));
    task.putArray("allowedFields").add("meaning").add("connections");
    task.putArray("editableConnectionIndices").add(0);
    task.putArray("namedErrors").add("EXPLAIN_CURRENT_MEANING");
    ObjectNode candidate = task.putArray("candidateMenu").addObject();
    candidate.put("category", "links").put("key", CURRENT_ID).set("record", record.deepCopy());
    task.putArray("sourceMenu").addObject().put("sourceRef", "S1").put("blockRef", "B1");
    recipe.putObject("actualInput").put("selectedBody", "frozen source body");
    recipe.putObject("sourceMap").putArray("readingBlocks").addObject()
        .put("sourceRef", "S1").put("blockRef", "B1");
    recipe.putArray("requiredSourceBlocks").addObject().put("sourceRef", "S1").put("blockRef", "B1");
    recipe.putArray("namedErrors").add("EXPLAIN_CURRENT_MEANING");
    ArrayNode history = wire.putArray("historicalAttempts");
    for (int round = 1; round <= 2; round++) {
      ObjectNode attempt = history.addObject().put("round", round);
      attempt.put("policyVersion", "ontology-record-correction-policy-v4");
      attempt.putObject("policyReference").put("fileName", "previous-policy.json")
          .put("sha256", "b".repeat(64));
      attempt.put("materialVersion", "ontology-refinement-material-v3");
      attempt.put("responseVersion", "ontology-refinement-response-v3");
      attempt.put("priorRunId", "analysis-run:" + Integer.toHexString(round + 10).repeat(64));
      attempt.put("taskKey", "past-patch-" + round).put("inputFingerprint", "c".repeat(64));
      attempt.put("outcomeSha256", "d".repeat(64)).put("rawSha256", "e".repeat(64));
    }
    return wire;
  }

  private static ObjectNode checkpoint() {
    ObjectNode reference = JSON.objectNode();
    reference.putObject("address").put("runId", "analysis-run:" + "4".repeat(64))
        .put("analysisStepKey", "repository-knowledge").put("moduleNumber", 6)
        .put("moduleKey", "ontology-catalog-publisher");
    reference.put("moduleArtifactRoot", "module-root:" + "f".repeat(64));
    reference.put("moduleReceiptId", "module-receipt:" + "a".repeat(64));
    reference.put("moduleReceiptSha256", "b".repeat(64));
    return reference;
  }

  private static ObjectNode reference(String pointer, String hash) {
    ObjectNode reference = JSON.objectNode();
    reference.set("checkpoint", checkpoint());
    return reference.put("fileName", "ontology-catalog.json").put("recordPath", pointer)
        .put("recordSha256", hash);
  }

  private static String stableIdentity(String preimage) {
    ObjectNode identity = JSON.objectNode().put("sourceBasisKey", BASIS);
    identity.put("originalTaskKey", ORIGINAL_TASK).put("category", "links");
    identity.putNull("recordKey").put("recordPath", ORIGINAL_PATH);
    identity.put("originalPreimageSha256", preimage);
    return digest(identity);
  }

  private static String digest(JsonNode value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(CANONICAL.encodeCanonical(value).copyToByteArray()));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static ObjectNode origin(ObjectNode wire) { return (ObjectNode) wire.path("originAnchor"); }
  private static ObjectNode receipt(ObjectNode wire) { return (ObjectNode) origin(wire).path("originalBuildReceipt"); }
  private static ObjectNode baseline(ObjectNode wire) { return (ObjectNode) wire.path("currentBaseline"); }
  private static ObjectNode currentBefore(ObjectNode wire) { return (ObjectNode) baseline(wire).path("currentEditBefore"); }
  private static ObjectNode currentRecord(ObjectNode wire) { return (ObjectNode) currentBefore(wire).path("record"); }
  private static String currentHash(ObjectNode wire) { return currentBefore(wire).path("recordSha256").asText(); }
  private static ObjectNode permission(ObjectNode wire) { return (ObjectNode) wire.path("permissions"); }
  private static ObjectNode next(ObjectNode wire) { return (ObjectNode) wire.path("nextRecipe"); }
  private static ObjectNode task(ObjectNode wire) { return (ObjectNode) next(wire).path("taskTemplate"); }
  private static ObjectNode candidate(ObjectNode wire) { return (ObjectNode) task(wire).path("candidateMenu").get(0); }
}
