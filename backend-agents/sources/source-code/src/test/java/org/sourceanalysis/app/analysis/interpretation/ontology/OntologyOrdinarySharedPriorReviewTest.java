package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** The existing projector/restorer supplies an actual shared-prior view from retained source captures. */
class OntologyOrdinarySharedPriorReviewTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final String ROOT = "/analysis/ontology/reading-driven-retained-projected-captures/";

  @Test void nestedSharedPriorPathsAndOriginalTaskIdsDoNotChangeTheSecondRoundAnswerContract() throws Exception {
    ObjectNode provenance = (ObjectNode) JSON.parseStrictJson(resource(ROOT + "provenance.json"));
    Map<String, OntologyUseJobOutcome> captures = new LinkedHashMap<>();
    for (String file : List.of("local-1.json", "local-2.json", "reference.json", "computation.json", "business-binding.json")) {
      ImmutableBytes bytes = resource(ROOT + file);
      assertThat(OntologyPublicationSupport.sha256Hex(bytes.copyToByteArray()))
          .isEqualTo(provenance.path("files").path(file).path("sha256").asText());
      var capture = OntologyUseJobOutcome.fromJson((ObjectNode) JSON.parseStrictJson(bytes));
      captures.put(capture.taskRef(), capture);
    }
    UseTaskManifest manifest = UseTaskManifest.reopen(resource(ROOT + "manifest.json"));
    OntologyUseJobOutcome capture = captures.values().stream().filter(value -> value.kind() == OntologyUseKind.REFERENCE)
        .findFirst().orElseThrow();
    ObjectNode saved = capture.toJson(), snapshot = capture.preparedSnapshot(), map = (ObjectNode) snapshot.path("sourceMap");
    ObjectNode oldModel = (ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(Base64.getDecoder()
        .decode(snapshot.at("/request/untrustedInputBase64").asText())));
    var prerequisites = OntologyUsePrerequisites.of(manifest.task(capture.taskRef()).dependencyTaskRefs().stream()
        .map(ref -> captures.get(ref).snapshot().orElseThrow()).toList());
    ObjectNode basis = OntologyRequestFactory.restoreReadingDrivenInput(OntologyRequestFactory.SCOPED_READING_PROJECTION,
        manifest, capture.taskRef(), oldModel, map, prerequisites);
    var projection = OntologyModelEvidenceProjection.projectSharedPriorReading(basis, map);
    ObjectNode sharedMap = map.deepCopy(); sharedMap.set("readingProjectionReceipt", projection.receipt());
    sharedMap.put("readingProjectionReceiptSha256", hash(projection.receipt()));
    ObjectNode model = projection.input();
    assertThat(OntologyRequestFactory.restoreReadingDrivenInput(OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION,
        manifest, capture.taskRef(), model, sharedMap, prerequisites)).isEqualTo(basis);
    assertThat(model.at("/modelInputRepresentation/taskAddresses")).isNotEmpty();
    assertThat(model.at("/taskPrerequisites/0/taskRef").isIntegralNumber()).isTrue();
    ObjectNode beforeModel = model.deepCopy();

    OntologyRecordRef nativeRef = OntologyUsePrerequisites.completeRecordDirectory(capture.response().orElseThrow()).stream()
        .filter(ref -> ref.category().equals("relations")).findFirst().orElseThrow();
    JsonNode value = capture.response().orElseThrow().toJson().at(nativeRef.path());
    ArrayNode records = N.arrayNode(); ObjectNode row = records.addObject().put("recordRef", "record:retained-relation")
        .put("category", nativeRef.category());
    row.set("value", value.deepCopy()); row.set("nativeRef", nativeRef.toJson());
    ObjectNode menu = N.objectNode().put("schemaVersion", "ontology-reading-driven-claim-review-questions")
        .put("materialTaskRef", capture.taskRef()).put("scopeRef", "scope:shared-prior");
    ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "MODEL_RECORD");
    question.putArray("targetRefs").add("record:retained-relation"); question.putArray("reviewedFields").add("meaning");
    question.putArray("operationRefs"); question.putArray("sourceObservationRefs");
    ObjectNode packet = N.objectNode(); packet.putArray("sourceUnits"); packet.putArray("codeUnits");
    packet.putObject("taskCodeUnits").putArray(capture.taskRef()); packet.putObject("taskSourceAliases");
    packet.putObject("recordSourceTasks").put("record:retained-relation", capture.taskRef());
    ArrayNode bindings = N.arrayNode(); ObjectNode binding = bindings.addObject().put("recordRef", "record:retained-relation")
        .put("category", nativeRef.category()).put("valueSha256", hash(value)); binding.set("nativeRef", nativeRef.toJson());
    ObjectNode authority = N.objectNode().put("privateMaterialOutcomeSha256", hash(saved))
        .put("preparedMaterialSha256", hash(snapshot)).put("questionMenuSha256", hash(menu))
        .put("restoredMaterialSha256", hash(basis)).put("sourceProjectionRule", OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION)
        .put("modelEvidenceSha256", hash(model)).put("nativeRecordBindingsSha256", hash(bindings));
    var prepare = OntologyRefinementMaterial.class.getDeclaredMethod("prepareReadingDrivenClaimReviewGoals", ArrayNode.class,
        ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class,
        String.class, String.class, ObjectNode.class);
    prepare.setAccessible(true);
    ArrayNode goals = (ArrayNode) prepare.invoke(null, records, packet, basis, model, menu, N.objectNode().put("model", "scripted"),
        "snapshot:retained", "saved-model-with-native-record-refs", authority);
    ObjectNode goal = (ObjectNode) goals.get(0);
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", (ObjectNode) goal.path("input"), (ObjectNode) goal.path("sourceMap"));
    assertThat(prepared.input().path("evidenceMaterial")).isEqualTo(beforeModel);
    assertThat(model).isEqualTo(beforeModel);
    String prompt = prepared.request().systemInstructions();
    assertThat(prompt).contains(new String(resource("/prompts/evidence-ontology/compact-reading/common.zh.txt").copyToByteArray(), java.nio.charset.StandardCharsets.UTF_8),
        new String(resource("/prompts/evidence-ontology/shared-prior-reading/common.zh.txt").copyToByteArray(), java.nio.charset.StandardCharsets.UTF_8),
        "只解释 /evidenceMaterial", "本轮回答严格服从当前JSON Schema和本轮taskRef");
    assertThat(prompt.indexOf("只解释 /evidenceMaterial")).isLessThan(prompt.indexOf("referencePaths 和 evidencePaths"));
    assertThat(prepared.schema().at("/properties/taskRef/const").asText()).isEqualTo("scope:shared-prior:read");
    assertThat(prepared.schema().at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-reading-driven-claim-review-response");
    assertThat(prepared.input().path("records")).isEqualTo(records);
  }

  private static ImmutableBytes resource(String path) throws Exception {
    try (InputStream input = OntologyOrdinarySharedPriorReviewTest.class.getResourceAsStream(path)) {
      if (input == null) throw new AssertionError("Missing retained resource: " + path);
      return ImmutableBytes.copyOf(input.readAllBytes());
    }
  }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
}
