package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Retained real CLI captures from a simulated transport; this test never starts a provider. */
class OntologyReadingDrivenInputRestorationTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final String ROOT = "/analysis/ontology/reading-driven-retained-projected-captures/";
  private static final String RULE = OntologyRequestFactory.SCOPED_READING_PROJECTION;

  @Test
  void retainedProjectedReferenceComputationAndBindingRestoreTheExactFullInput() throws Exception {
    Fixture fixture = fixture();
    for (OntologyUseKind kind : List.of(OntologyUseKind.REFERENCE, OntologyUseKind.COMPUTATION,
        OntologyUseKind.BUSINESS_BINDING)) {
      Capture capture = fixture.capture(kind);
      ObjectNode savedBefore = capture.saved().deepCopy(), modelBefore = capture.model().deepCopy();
      ObjectNode mapBefore = capture.sourceMap().deepCopy();
      ObjectNode restored = restore(RULE, fixture, capture, capture.model(), capture.sourceMap(),
          fixture.prerequisites(capture));

      assertThat(sha(JSON.encodeCanonical(restored).copyToByteArray()))
          .isEqualTo(capture.sourceMap().at("/readingProjectionReceipt/validationBasisSha256").asText());
      assertThat(restored.path("schemaVersion").asText()).isEqualTo("ontology-reading-driven-input");
      assertThat(restored.at("/task/taskRef").asText()).isEqualTo(capture.outcome().taskRef());
      for (String field : List.of("sourceUnits", "necessaryLinks", "uses", "technicalGaps"))
        assertThat(restored.path(field).isArray()).as(kind + " " + field).isTrue();
      assertThat(restored.path("sourceUnits")).isNotEmpty();
      assertThat(restored.path("bodyStore")).isEqualTo(capture.model().path("bodyStore"));
      assertThat(restored.has("readingColumnShapes")).isFalse();
      OntologyUseRequestAssembler.verifyReadingDrivenAuthority(fixture.manifest(), capture.outcome().taskRef(),
          capture.sourceMap(), fixture.prerequisites(capture), restored);
      if (kind == OntologyUseKind.BUSINESS_BINDING)
        assertThat(restored.path("availableBindings")).isEqualTo(capture.sourceMap().path("availableBindings"));
      assertThat(capture.saved()).isEqualTo(savedBefore);
      assertThat(capture.model()).isEqualTo(modelBefore);
      assertThat(capture.sourceMap()).isEqualTo(mapBefore);
      restored.put("testMutation", true);
      assertThat(capture.saved().toString()).doesNotContain("testMutation");
    }
  }

  @Test
  void restorationRejectsFrozenRuleTaskModelMapAndPrerequisiteDrift() throws Exception {
    Fixture fixture = fixture();
    Capture reference = fixture.capture(OntologyUseKind.REFERENCE);
    Capture binding = fixture.capture(OntologyUseKind.BUSINESS_BINDING);
    assertThatThrownBy(() -> restore(OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION,
        fixture, reference, reference.model(), reference.sourceMap(), fixture.prerequisites(reference)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> restoreMethod().invoke(null, RULE, fixture.manifest(), binding.outcome().taskRef(),
        reference.model(), reference.sourceMap(), fixture.prerequisites(reference)))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode changedModel = reference.model().deepCopy();
    ((ObjectNode) changedModel.path("bodyStore").get(0)).put("text", "substituted source");
    assertThatThrownBy(() -> restore(RULE, fixture, reference, changedModel, reference.sourceMap(),
        fixture.prerequisites(reference))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode changedMap = binding.sourceMap().deepCopy();
    ((ObjectNode) changedMap.at("/availableBindings/binding-1/relationRef"))
        .put("path", "/ontology/relations/999");
    assertThatThrownBy(() -> restore(RULE, fixture, binding, binding.model(), changedMap,
        fixture.prerequisites(binding))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode historicalMap = reference.sourceMap().deepCopy();
    historicalMap.remove("readingDrivenRecords");
    assertThatThrownBy(() -> restore(RULE, fixture, reference, reference.model(), historicalMap,
        fixture.prerequisites(reference))).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> restore(RULE, fixture, binding, binding.model(), binding.sourceMap(),
        OntologyUsePrerequisites.none())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void ordinaryReferenceReviewAcceptsItsRestoredMaterialWithoutLegacyWriteBindings() throws Exception {
    Fixture fixture = fixture(); Capture capture = fixture.capture(OntologyUseKind.REFERENCE);
    // Existing authenticated restoration is used only to isolate the independent material defect.
    Method basis = OntologyRequestFactory.class.getDeclaredMethod("verifiedScopedProjectionBasis", String.class,
        UseTaskManifest.Task.class, ObjectNode.class, ObjectNode.class);
    basis.setAccessible(true);
    ObjectNode material = (ObjectNode) basis.invoke(null, RULE, fixture.manifest().task(capture.outcome().taskRef()),
        capture.model(), capture.sourceMap());
    assertThat(material.has("writeBindings")).isFalse();
    assertThat(material.path("taskPrerequisites")).isNotEmpty();
    String task = capture.outcome().taskRef();
    ObjectNode packet = N.objectNode();
    packet.putArray("sourceUnits"); packet.putArray("codeUnits");
    packet.putObject("taskCodeUnits").putArray(task); packet.putObject("taskSourceAliases");
    packet.putObject("recordSourceTasks").put("record:retained-relation", task);
    ArrayNode records = N.arrayNode();
    records.addObject().put("recordRef", "record:retained-relation").put("category", "relations")
        .set("value", capture.outcome().response().orElseThrow().toJson().at("/ontology/relations/0").deepCopy());
    ObjectNode menu = N.objectNode().put("schemaVersion", "ontology-reading-driven-claim-review-questions")
        .put("materialTaskRef", task).put("scopeRef", "scope:retained-reference");
    ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "MODEL_RECORD");
    question.putArray("targetRefs").add("record:retained-relation");
    question.putArray("reviewedFields").add("meaning"); question.putArray("operationRefs");
    question.putArray("sourceObservationRefs");
    ObjectNode model = N.objectNode().put("model", "luna").put("reasoningEffort", "low")
        .put("serviceTier", "default").put("fastMode", false);
    ArrayNode goals = materialGoals("prepareReadingDrivenClaimReviewGoals", records, packet, material, menu, model);
    assertThat(goals).hasSize(1);
    assertThat(goals.at("/0/input/evidenceMaterial")).isEqualTo(material);
    assertThat(goals.at("/0/input/evidenceMaterial/sourceUnits")).isNotEmpty();
    assertThat(goals.at("/0/input/records")).isEqualTo(records);

    ObjectNode legacyMenu = menu.deepCopy().put("schemaVersion", "ontology-existing-claim-questions");
    assertThatThrownBy(() -> materialGoals("prepareExistingClaimReviewGoals", records, packet, material,
        legacyMenu, model)).isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("writeBindings");
    ObjectNode malformed = material.deepCopy().put("taskPrerequisites", "invalid");
    assertThatThrownBy(() -> materialGoals("prepareReadingDrivenClaimReviewGoals", records, packet, malformed,
        menu, model)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("taskPrerequisites");
  }

  private static ArrayNode materialGoals(String method, ArrayNode records, ObjectNode packet,
      ObjectNode material, ObjectNode menu, ObjectNode model) throws Exception {
    Method prepare = OntologyRefinementMaterial.class.getDeclaredMethod(method, ArrayNode.class,
        ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, String.class);
    prepare.setAccessible(true);
    try { return (ArrayNode) prepare.invoke(null, records, packet, material, menu, model, "snapshot:retained"); }
    catch (InvocationTargetException failure) { throw cause(failure); }
  }

  private static ObjectNode restore(String rule, Fixture fixture, Capture capture, ObjectNode model,
      ObjectNode sourceMap, OntologyUsePrerequisites prerequisites) throws Exception {
    try { return (ObjectNode) restoreMethod().invoke(null, rule, fixture.manifest(), capture.outcome().taskRef(),
        model, sourceMap, prerequisites); }
    catch (InvocationTargetException failure) { throw cause(failure); }
  }

  private static Method restoreMethod() {
    try { return OntologyRequestFactory.class.getMethod("restoreReadingDrivenInput", String.class,
        UseTaskManifest.class, String.class, ObjectNode.class, ObjectNode.class, OntologyUsePrerequisites.class); }
    catch (NoSuchMethodException missing) {
      throw new AssertionError("Ordinary captured projections need a verified full-input restoration facade", missing);
    }
  }

  private static Exception cause(InvocationTargetException failure) {
    if (failure.getCause() instanceof Exception cause) return cause;
    throw new AssertionError(failure.getCause());
  }

  private static Fixture fixture() throws Exception {
    ObjectNode provenance = (ObjectNode) JSON.parseStrictJson(resource("provenance.json"));
    assertThat(provenance.path("frozenProjectionRule").asText()).isEqualTo(RULE);
    Map<String, Capture> captures = new LinkedHashMap<>();
    for (String file : List.of("local-1.json", "local-2.json", "reference.json", "computation.json", "business-binding.json")) {
      ImmutableBytes bytes = resource(file);
      assertThat(sha(bytes.copyToByteArray())).isEqualTo(provenance.path("files").path(file).path("sha256").asText());
      ObjectNode saved = (ObjectNode) JSON.parseStrictJson(bytes);
      var outcome = OntologyUseJobOutcome.fromJson(saved);
      ObjectNode snapshot = outcome.preparedSnapshot();
      ObjectNode model = (ObjectNode) JSON.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder()
          .decode(snapshot.at("/request/untrustedInputBase64").asText())));
      captures.put(outcome.taskRef(), new Capture(saved, outcome, model, (ObjectNode) snapshot.path("sourceMap")));
    }
    ImmutableBytes manifestBytes = resource("manifest.json");
    assertThat(sha(manifestBytes.copyToByteArray())).isEqualTo(provenance.at("/files/manifest.json/sha256").asText());
    return new Fixture(UseTaskManifest.reopen(manifestBytes), captures);
  }

  private static ImmutableBytes resource(String file) throws Exception {
    try (InputStream input = OntologyReadingDrivenInputRestorationTest.class.getResourceAsStream(ROOT + file)) {
      if (input == null) throw new AssertionError("Missing retained simulated fixture: " + file);
      return ImmutableBytes.copyOf(input.readAllBytes());
    }
  }

  private static String sha(byte[] bytes) throws Exception {
    return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private record Capture(ObjectNode saved, OntologyUseJobOutcome outcome, ObjectNode model, ObjectNode sourceMap) {}
  private record Fixture(UseTaskManifest manifest, Map<String, Capture> captures) {
    Capture capture(OntologyUseKind kind) {
      return captures.values().stream().filter(c -> c.outcome().kind() == kind).findFirst().orElseThrow();
    }
    OntologyUsePrerequisites prerequisites(Capture capture) {
      return OntologyUsePrerequisites.of(manifest.task(capture.outcome().taskRef()).dependencyTaskRefs().stream()
          .map(ref -> captures.get(ref).outcome().snapshot().orElseThrow()).toList());
    }
  }
}
