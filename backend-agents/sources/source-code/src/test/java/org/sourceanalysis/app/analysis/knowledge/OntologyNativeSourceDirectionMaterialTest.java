package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct model-material projection checks for source-native direction-only repairs. */
class OntologyNativeSourceDirectionMaterialTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final String RECORD = "record:neutral";
  private static final String BINDING = "/comparisons/comparison-3/bindings/0";
  private static final String RECORD_PATH = BINDING + "/relation";
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @Test
  void correctMaterialProjectsTheOriginalPairAndCanBeReplayed() {
    Fixture fixture = fixture("CORRECT", "repair:one");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", fixture.input(), fixture.sourceMap());
    ObjectNode sent = sent(prepared.request().untrustedInputJson());
    JsonNode programRef = sent.at("/programRefs/record:neutral");

    assertThat(programRef.path("beforeResolution")).isEqualTo(project(fixture.context(), fixture.before()));
    assertThat(programRef.path("reference")).isEqualTo(fixture.context().path("reference"));
    assertThat(programRef.path("firstDefinition")).isEqualTo(fixture.input().at("/records/1/value"));
    assertThat(programRef.path("secondDefinition")).isEqualTo(fixture.input().at("/records/2/value"));
    assertThat(sent.at("/records/0/value")).isEqualTo(fixture.before());
    assertThat(sent.at("/records/0/value/fromEntityRef").isMissingNode()).isTrue();
    assertThat(prepared.schema().at(
        "/properties/questionAnswers/properties/issue:one/properties/items/items/properties/statement/properties/changes/properties/~1direction/enum"))
        .isEqualTo(N.arrayNode().add("FIRST_TO_SECOND").add("SECOND_TO_FIRST"));

    var replayed = OntologyRefinementMaterial.prepareScopedLive("CORRECT", sent, fixture.sourceMap());
    assertThat(replayed.request().untrustedInputJson()).isEqualTo(prepared.request().untrustedInputJson());

    ObjectNode forged = sent.deepCopy();
    ((ObjectNode) forged.at("/programRefs/record:neutral/beforeResolution/fromEntityRef"))
        .put("path", "/ontology/entities/999");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CORRECT", forged, fixture.sourceMap()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void checkMaterialReprojectsOnlyTheActualDirectionProposal() {
    Fixture fixture = fixture("CORRECT", "repair:one");
    ObjectNode proposal = directionProposal("repair:one", "SECOND_TO_FIRST");
    ObjectNode input = fixture.input().deepCopy().put("taskRef", "check:one");
    input.remove(java.util.List.of("priorProposal", "errors", "lockedRecordRefs"));
    input.set("actualProposal", proposal);
    input.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode sourceMap = fixture.sourceMap().deepCopy();
    ((ObjectNode) sourceMap.path("scopedReadingTask")).put("stage", "CHECK").put("taskKey", "check:one");

    var prepared = OntologyRefinementMaterial.prepareScopedLive("CHECK", input, sourceMap);
    ObjectNode sent = sent(prepared.request().untrustedInputJson());
    JsonNode programRef = sent.at("/programRefs/record:neutral");
    ObjectNode after = fixture.before().deepCopy().put("direction", "SECOND_TO_FIRST");

    assertThat(sent.at("/currentRecord/value/direction").asText()).isEqualTo("SECOND_TO_FIRST");
    assertThat(programRef.path("beforeResolution")).isEqualTo(project(fixture.context(), fixture.before()));
    assertThat(programRef.path("afterResolution")).isEqualTo(project(fixture.context(), after));
    assertThat(programRef.path("reference")).isEqualTo(fixture.context().path("reference"));
    assertThat(programRef.path("firstDefinition")).isEqualTo(input.at("/records/1/value"));
    assertThat(programRef.path("secondDefinition")).isEqualTo(input.at("/records/2/value"));

    var replayed = OntologyRefinementMaterial.prepareScopedLive("CHECK", sent, sourceMap);
    assertThat(replayed.request().untrustedInputJson()).isEqualTo(prepared.request().untrustedInputJson());

    ObjectNode forged = sent.deepCopy();
    ((ObjectNode) forged.at("/programRefs/record:neutral/afterResolution/toEntityRef"))
        .put("path", "/ontology/entities/999");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", forged, sourceMap))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Fixture fixture(String stage, String task) {
    ObjectNode before = N.objectNode().put("meaning", "neutral source relation")
        .put("direction", "FIRST_TO_SECOND");
    before.putObject("cardinality").put("from", "MANY").put("to", "ONE");
    before.putArray("conditions").add("neutral condition");
    ObjectNode reference = N.objectNode().put("kind", "PROPERTY").put("field", "ownerId");
    ObjectNode input = OntologyNativeIssueRepairTest.repairInput(before);
    ((ObjectNode) input.at("/records/0/nativeRef")).put("path", RECORD_PATH);
    ((ArrayNode) input.at("/allowedChanges/0/fields")).removeAll();
    ((ArrayNode) input.at("/allowedChanges/0/fields")).add("/direction");
    ((ObjectNode) input.at("/questions/0")).put("problem", "The source direction needs independent review");
    ((ObjectNode) input.at("/errors/0")).put("fieldPath", "/direction");
    input.putArray("knownIssues");

    ObjectNode taskContext = input.putObject("taskContexts").putObject("local:neutral");
    ObjectNode aliases = taskContext.putObject("entityAliases");
    aliases.set("target-source", entity("/ontology/entities/0"));
    aliases.set("target-current", entity("/ontology/entities/1"));
    ObjectNode endpointScope = taskContext.putObject("endpointScopes").putObject("comparison-3");
    endpointScope.putObject("candidateDefinitions").set("target-source", entity("/ontology/entities/0"));
    endpointScope.putObject("currentDefinitions").set("target-current", entity("/ontology/entities/1"));
    taskContext.putObject("relationBindings");
    taskContext.putArray("businessUses");

    ObjectNode context = N.objectNode().put("bindingPath", BINDING)
        .put("firstAlias", "target-source").put("secondAlias", "target-current")
        .put("sourceMapSha256", hash(N.objectNode().put("sourceMap", "captured-source-fixture")));
    context.set("firstRef", entity("/ontology/entities/0"));
    context.set("secondRef", entity("/ontology/entities/1"));
    context.set("reference", reference);
    context.put("contextSha256", hash(context));

    ObjectNode wire = sourceDirectionPolicy(before, context);
    ObjectNode sourceMap = OntologyNativeIssueRepairTest.repairMap(wire, stage, task);
    sourceMap.put("nativeReadingRepresentation", OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    sourceMap.putObject("nativeSourceDirectionContexts").set(RECORD, context.deepCopy());
    return new Fixture(input, sourceMap, context, before);
  }

  private static ObjectNode sourceDirectionPolicy(ObjectNode before, ObjectNode context) {
    String preimage = hash(before);
    ObjectNode wire = N.objectNode().put("schemaVersion", "ontology-native-source-direction-repair-policy")
        .put("sourceBasisKey", "source:neutral").put("originalTaskKey", "local:neutral")
        .put("category", "relations").put("recordPath", RECORD_PATH).put("recordRef", RECORD)
        .put("originalPreimageSha256", preimage).put("currentPreimageSha256", preimage)
        .put("originalRawSha256", "a".repeat(64)).put("originalResponseSha256", "b".repeat(64))
        .put("stableIdentity", OntologyRecordCorrectionPolicy.identity(
            "source:neutral", "local:neutral", "relations", null, RECORD_PATH, preimage));
    wire.putArray("allowedFieldPaths").add("/direction");
    wire.putArray("lockedFieldPaths").add("/cardinality").add("/conditions").add("/meaning");
    wire.putArray("endpointCandidates");
    wire.set("sourceDirectionContext", context.deepCopy());
    return wire;
  }

  private static ObjectNode directionProposal(String task, String direction) {
    ObjectNode proposal = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response")
        .put("taskRef", task);
    ObjectNode answer = proposal.putObject("questionAnswers").putObject("issue:one").put("outcome", "PROPOSE");
    answer.putArray("missingSources");
    ObjectNode statement = answer.putArray("items").addObject().put("mode", "NEW_STATEMENT")
        .putObject("statement").put("kind", "NATIVE_REPAIR").put("targetRef", RECORD)
        .put("scope", "neutral source selection");
    statement.putObject("changes").put("/direction", direction);
    statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
    return proposal;
  }

  private static ObjectNode sent(org.sourceanalysis.app.artifact.ImmutableBytes json) {
    return (ObjectNode) CODEC.parseCanonical(json);
  }

  private static ObjectNode project(ObjectNode context, ObjectNode relation) {
    return OntologyNativeReadingHandoff.projectSourceDirectionEndpoints(context, relation);
  }

  private static ObjectNode entity(String path) {
    return N.objectNode().put("taskRef", "local:neutral").put("category", "entities").put("path", path);
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private record Fixture(ObjectNode input, ObjectNode sourceMap, ObjectNode context, ObjectNode before) {}
}
