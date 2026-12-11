package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Composition contract for exact source-native direction diagnostics and their origin context. */
class OntologyNativeSourceDirectionCompositionTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final String RECORD = "relation:one";
  private static final String MATERIAL_RECORD = "record:neutral";
  private static final String BINDING = "/comparisons/comparison-3/bindings/0";
  private static final String RECORD_PATH = BINDING + "/relation";
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @TempDir Path directory;

  @Test
  void exactDirectionDiagnosticCreatesDirectionOnlyGoalWithBothEndpointDefinitions() throws Exception {
    ObjectNode raw = rawRelation();
    ObjectNode group = directionGroup(raw, false);
    addKnownCardinalityIssue(group);
    ObjectNode result = derive(group, view(raw, "/direction"));

    assertThat(result.path("goals")).as(result.path("unresolvedTargets").toString()).hasSize(1);
    ObjectNode goal = (ObjectNode) result.at("/goals/0");
    ObjectNode policy = (ObjectNode) goal.at("/sourceMap/nativeRepairPolicy");
    assertThat(policy.path("schemaVersion").asText()).isEqualTo("ontology-native-source-direction-repair-policy");
    assertThat(policy.path("allowedFieldPaths")).isEqualTo(N.arrayNode().add("/direction"));
    assertThat(policy.path("lockedFieldPaths").toString())
        .contains("/cardinality", "/conditions", "/meaning").doesNotContain("/direction");
    assertThat(policy.path("endpointCandidates")).isEmpty();
    assertThat(policy.path("sourceDirectionContext"))
        .isEqualTo(goal.at("/sourceMap/nativeSourceDirectionContexts/relation:one"));

    assertThat(goal.at("/input/allowedChanges/0/fields")).isEqualTo(N.arrayNode().add("/direction"));
    assertThat(goal.at("/input/records").findValuesAsText("recordRef")).contains("record:neutral", "object:one");
    assertThat(goal.at("/input/lockedRecordRefs").toString())
        .contains("\"record:neutral\"", "\"object:one\"");
    assertThat(record(goal, "record:neutral").path("value"))
        .isEqualTo(group.at("/input/records/3/value/definition"));
    assertThat(record(goal, "object:one").path("value"))
        .isEqualTo(group.at("/input/records/1/value/definition"));
    assertThat(record(goal, RECORD).path("value")).isEqualTo(raw);
    assertThat(record(goal, RECORD).at("/value/cardinality")).isEqualTo(raw.path("cardinality"));
    assertThat(goal.at("/input/knownIssues/0/issueRef").asText()).isEqualTo("known:cardinality-review");
    assertThat(goal.at("/input/questions/0/problem").asText()).contains("/direction").doesNotContain("/cardinality");
  }

  @Test
  void sourceDirectionContextWithAnEndpointAliasThatDoesNotMatchItsDefinitionIsRejected() throws Exception {
    ObjectNode raw = rawRelation();
    ObjectNode group = directionGroup(raw, true);
    ObjectNode result = derive(group, view(raw, "/direction"));

    assertThat(result.path("goals")).isEmpty();
    assertThat(result.at("/unresolvedTargets").findValuesAsText("recordRef")).contains(RECORD);
  }

  @Test
  void fromReferenceDiagnosticIsNotTranslatedIntoDirectionPermission() throws Exception {
    ObjectNode raw = rawRelation();
    ObjectNode group = directionGroup(raw, false);
    ObjectNode result = derive(group, view(raw, "/fromRef"));

    assertThat(result.path("goals")).isEmpty();
    assertThat(result.at("/unresolvedTargets").findValuesAsText("recordRef")).contains(RECORD);
  }

  @Test
  void sourceDirectionSliceKeepsAcceptedDirectionSeparateFromRejectedWholeRecord() throws Exception {
    SourceDirectionPair pair = sourceDirectionPair(InvalidPair.NONE);

    ObjectNode slice = invokeSourceDirectionSlice(pair);

    assertThat(slice.path("sourceRecordRef").asText()).isEqualTo(MATERIAL_RECORD);
    assertThat(slice.path("direction").asText()).isEqualTo("SECOND_TO_FIRST");
    assertThat(slice.path("fromEntityRef")).isEqualTo(pair.context().path("secondRef"));
    assertThat(slice.path("toEntityRef")).isEqualTo(pair.context().path("firstRef"));
    assertThat(slice.path("beforeSha256").asText()).isEqualTo(hash(pair.before()));
    assertThat(slice.path("afterSha256").asText()).isEqualTo(hash(pair.after()));
    assertThat(slice.path("proposalTaskRef").asText()).isEqualTo("repair:one");
    assertThat(slice.path("checkTaskRef").asText()).isEqualTo("check:one");
    assertThat(slice.path("acceptedFieldPaths")).isEqualTo(N.arrayNode().add("/direction"));
    assertThat(slice.path("atomicReview")).isEqualTo(pair.checkResponse().path("atomicReviews").path(pair.atomRef()));
    assertThat(slice.path("recordReview")).isEqualTo(pair.checkResponse().path("recordReview"));
    assertThat(slice.at("/recordReview/decision").asText()).isEqualTo("REJECT");
    assertThat(slice.at("/recordReview/remainingIssues")).hasSize(1);
    assertThat(slice.at("/recordReview/remainingIssues/0/fieldPath").asText()).isEqualTo("/cardinality/to");
    assertThat(slice.path("wholeRecordAccepted").asBoolean()).isFalse();
    assertThat(slice.has("after")).isFalse();
    assertThat(slice.has("afterValue")).isFalse();
    assertThat(pair.before().has("fromEntityRef")).isFalse();
    assertThat(pair.before().has("toEntityRef")).isFalse();
    assertThat(pair.before().path("direction").asText()).isEqualTo("FIRST_TO_SECOND");
    assertThat(pair.before().path("cardinality")).isEqualTo(pair.after().path("cardinality"));
    assertThat(pair.before().path("meaning")).isEqualTo(pair.after().path("meaning"));
  }

  @Test
  void sourceDirectionSliceRejectsAnUnacceptedOrUnboundPair() {
    for (InvalidPair invalid : InvalidPair.values()) {
      if (invalid == InvalidPair.NONE) continue;
      assertThatThrownBy(() -> invokeSourceDirectionSlice(sourceDirectionPair(invalid)))
          .as("invalid source-direction pair %s must not produce a slice", invalid)
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void cumulativeEndpointChecksThePublishedCurrentDefinitionRatherThanOnlyOriginalOrigins() throws Exception {
    ObjectNode definition = N.objectNode().put("businessName", "neutral object");
    ObjectNode origin = N.objectNode().put("recordRef", "record:endpoint").put("nativeValueSha256", hash(definition));
    ObjectNode endpoint = entity("/ontology/entities/0"); origin.set("nativeRef", endpoint);
    ObjectNode nativeView = N.objectNode(); nativeView.putArray("origins").add(origin);
    ObjectNode retained = N.objectNode(), parent = retained.putObject("nativeProjection");
    parent.putArray("origins").add(origin.deepCopy());
    ObjectNode row = parent.putArray("recordPool").addObject().put("recordRef", "record:endpoint")
        .put("revisionSha256", hash(definition));
    row.putArray("nativeFieldNames").add("businessName"); row.set("value", definition.deepCopy());
    invokeCumulativeEndpoint(retained, nativeView, endpoint);
    ObjectNode changed = definition.deepCopy().put("businessName", "a different identity");
    row.set("value", changed); row.put("revisionSha256", hash(changed));
    assertThatThrownBy(() -> invokeCumulativeEndpoint(retained, nativeView, endpoint))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void invokeCumulativeEndpoint(ObjectNode retained, ObjectNode nativeView, ObjectNode endpoint) throws Exception {
    Method method = OntologyReviewedComposition.class.getDeclaredMethod("requireCumulativeEndpoint", ObjectNode.class, ObjectNode.class, ObjectNode.class);
    method.setAccessible(true);
    try { method.invoke(null, retained, nativeView, endpoint); }
    catch (InvocationTargetException failed) {
      if (failed.getCause() instanceof RuntimeException runtime) throw runtime;
      throw failed;
    }
  }

  private ObjectNode derive(ObjectNode group, ObjectNode reviewed) {
    ArrayNode groups = N.arrayNode().add(group);
    PrivateModelJobResultStore store = new PrivateModelJobResultStore(directory,
        AnalysisRunId.parse("analysis-run:" + "9".repeat(64)), "ontology-refinement");
    return OntologyReviewedComposition.nativeCorrectionGoals(groups, reviewed, "source:neutral", store);
  }

  private static ObjectNode directionGroup(ObjectNode raw, boolean wrongContextAlias) throws Exception {
    ObjectNode group = existingRelationReviewGroup(raw);
    ObjectNode input = (ObjectNode) group.path("input");
    ObjectNode sourceMap = (ObjectNode) group.path("sourceMap");
    ((ObjectNode) input.at("/records/0/value/nativeRef")).put("path", RECORD_PATH);
    input.put("schemaVersion", "ontology-issue-guided-native-reading");

    ObjectNode taskContext = input.putObject("taskContexts").putObject("local:neutral");
    ObjectNode aliases = taskContext.putObject("entityAliases");
    aliases.set("target-source", entity("/ontology/entities/0"));
    aliases.set("target-current", entity("/ontology/entities/1"));
    ObjectNode endpointScope = taskContext.putObject("endpointScopes").putObject("comparison-3");
    endpointScope.putObject("candidateDefinitions").set("target-source", entity("/ontology/entities/0"));
    endpointScope.putObject("currentDefinitions").set("target-current", entity("/ontology/entities/1"));
    taskContext.putObject("relationBindings");
    taskContext.putArray("businessUses");

    ObjectNode anchor = (ObjectNode) sourceMap.at("/nativeRecordAnchors/relation:one");
    anchor.put("recordPath", RECORD_PATH);
    anchor.put("stableIdentity", OntologyRecordCorrectionPolicy.identity("source:neutral", "local:neutral",
        "relations", null, RECORD_PATH, hash(raw)));
    sourceMap.put("nativeReadingRepresentation", OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    ObjectNode context = sourceDirectionContext(sourceMap, wrongContextAlias);
    sourceMap.putObject("nativeSourceDirectionContexts").set(RECORD, context);
    return group;
  }

  private static ObjectNode sourceDirectionContext(ObjectNode originalSourceMap, boolean wrongAlias) {
    ObjectNode context = N.objectNode().put("bindingPath", BINDING)
        .put("firstAlias", "target-source").put("secondAlias", "target-current")
        .put("sourceMapSha256", hash(originalSourceMap));
    context.set("firstRef", entity("/ontology/entities/0"));
    context.set("secondRef", entity(wrongAlias ? "/ontology/entities/2" : "/ontology/entities/1"));
    context.set("reference", N.objectNode().put("kind", "PROPERTY").put("field", "ownerId"));
    context.put("contextSha256", hash(context));
    return context;
  }

  private static ObjectNode view(ObjectNode raw, String diagnosticPath) {
    ObjectNode view = N.objectNode();
    ObjectNode diagnosis = view.putObject("nativeReviews").putArray("detectedIssues").addObject()
        .put("recordRef", RECORD).put("nativeValueSha256", hash(raw));
    diagnosis.putObject("issue").put("targetRef", RECORD).put("fieldPath", diagnosticPath)
        .put("problemCode", "REFERENCE").put("text", "Independently inspect the exact source-native field").putArray("operationRefs");
    return view;
  }

  private static void addKnownCardinalityIssue(ObjectNode group) {
    ((ArrayNode) group.at("/input/records/0/value/knownIssues")).addObject()
        .put("issueRef", "known:cardinality-review")
        .put("fieldPath", RECORD_PATH + "/cardinality")
        .put("code", "CARDINALITY_REVIEW_REMAINS_OPEN");
  }

  private static ObjectNode existingRelationReviewGroup(ObjectNode raw) throws Exception {
    Method method = OntologyNativeIssueRepairTest.class.getDeclaredMethod("relationReviewGroup", ObjectNode.class);
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, raw);
  }

  private static ObjectNode rawRelation() {
    ObjectNode relation = N.objectNode().put("meaning", "Neutral native relation")
        .put("direction", "FIRST_TO_SECOND");
    relation.putObject("cardinality").put("from", "MANY").put("to", "ONE");
    relation.putArray("conditions").add("Neutral condition");
    return relation;
  }

  private static ObjectNode record(ObjectNode goal, String ref) {
    for (JsonNode row : goal.at("/input/records")) if (ref.equals(row.path("recordRef").asText())) return (ObjectNode) row;
    return N.objectNode();
  }

  private static ObjectNode entity(String path) {
    return N.objectNode().put("taskRef", "local:neutral").put("category", "entities").put("path", path);
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static SourceDirectionPair sourceDirectionPair(InvalidPair invalid) throws Exception {
    Method fixtureFactory = OntologyNativeSourceDirectionMaterialTest.class
        .getDeclaredMethod("fixture", String.class, String.class);
    fixtureFactory.setAccessible(true);
    Object materialFixture = fixtureFactory.invoke(null, "CORRECT", "repair:one");
    ObjectNode input = materialField(materialFixture, "input");
    ObjectNode sourceMap = materialField(materialFixture, "sourceMap");
    ObjectNode context = materialField(materialFixture, "context");
    ObjectNode before = materialField(materialFixture, "before");
    ObjectNode wire = (ObjectNode) sourceMap.path("nativeRepairPolicy").deepCopy();

    var correct = OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, sourceMap);
    ObjectNode proposal = materialProposal("repair:one", "SECOND_TO_FIRST");
    if (invalid == InvalidPair.OUTSIDE_DIRECTION) {
      ((ObjectNode) proposal.at("/questionAnswers/issue:one/items/0/statement/changes"))
          .put("/meaning", "unapproved meaning");
    }

    ObjectNode checkInput = input.deepCopy().put("taskRef", "check:one");
    checkInput.remove(java.util.List.of("priorProposal", "errors", "lockedRecordRefs"));
    checkInput.set("actualProposal", proposal.deepCopy());
    checkInput.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap = sourceMap.deepCopy();
    ((ObjectNode) checkMap.path("scopedReadingTask")).put("stage", "CHECK").put("taskKey", "check:one");
    var checked = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, checkMap);
    ObjectNode checkSent = (ObjectNode) CODEC.parseCanonical(checked.request().untrustedInputJson());
    ObjectNode after = before.deepCopy().put("direction", "SECOND_TO_FIRST");
    ObjectNode checkResponse = newCheckResponse(checkInput, checkSent, invalid);

    ObjectNode proposalRow = capture(correct, proposal);
    ObjectNode checkRow = capture(checked, checkResponse);
    if (invalid == InvalidPair.POLICY_DRIFT) {
      ((ObjectNode) checkRow.at("/outcome/metadata/sourceMap/nativeRepairPolicy/sourceDirectionContext/secondRef"))
          .put("path", "/ontology/entities/99");
    }
    if (invalid == InvalidPair.RAW_RESPONSE_DRIFT) {
      byte[] differentRaw = CODEC.encodeCanonical(N.objectNode().put("different", true)).copyToByteArray();
      ObjectNode raw = (ObjectNode) checkRow.path("raw");
      raw.put("actualBytes", differentRaw.length).put("capturedSha256", OntologyPublicationSupport.sha256Hex(differentRaw))
          .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(differentRaw));
    }
    return new SourceDirectionPair(wire, proposalRow, checkRow, before, after, context, checkResponse,
        checkInput.path("atoms").path(0).path("atomRef").asText());
  }

  private static ObjectNode newCheckResponse(ObjectNode checkInput, ObjectNode checkSent, InvalidPair invalid) {
    ObjectNode response = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response")
        .put("taskRef", "check:one");
    ObjectNode reviews = response.putObject("atomicReviews");
    for (JsonNode atom : checkInput.path("atoms")) {
      ObjectNode verdict = reviews.putObject(atom.path("atomRef").asText())
          .put("decision", invalid == InvalidPair.ATOMIC_REJECT ? "REJECT" : "ACCEPT")
          .put("reason", "Neutral independent direction review");
      String evidenceUnit = invalid == InvalidPair.BAD_EVIDENCE ? "unit:foreign" : "unit:one";
      verdict.putArray("evidence").addObject().put("unitRef", evidenceUnit).put("startLine", 1).put("endLine", 1);
    }
    response.putObject("unansweredRequirements").putArray("issue:one");
    if (invalid == InvalidPair.UNANSWERED_DIRECTION)
      ((ArrayNode) response.at("/unansweredRequirements/issue:one")).addObject()
          .put("originalFragment", "The direction question").put("explanation", "The direction remains unanswered");
    ObjectNode recordReview = response.putObject("recordReview").put("recordRef", MATERIAL_RECORD)
        .put("valueSha256", invalid == InvalidPair.WRONG_AFTER_SHA ? "0".repeat(64) : hash(checkSent.at("/currentRecord/value")))
        .put("decision", "REJECT").put("reason", "Cardinality still needs a separate review");
    recordReview.putObject("knownIssueDispositions");
    recordReview.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
    String remainingPath = invalid == InvalidPair.NON_CARDINALITY_ISSUE ? "/meaning" : "/cardinality/to";
    recordReview.putArray("remainingIssues").addObject().put("fieldPath", remainingPath)
        .put("problemCode", "BUSINESS_RULE").put("problem", "A separate cardinality or business question remains unresolved");
    return response;
  }

  private static ObjectNode capture(OntologyRefinementInput.PreparedRead prepared, ObjectNode response) {
    byte[] input = prepared.request().untrustedInputJson().copyToByteArray();
    byte[] schema = prepared.request().outputJsonSchema().copyToByteArray();
    byte[] raw = CODEC.encodeCanonical(response).copyToByteArray();
    ObjectNode row = N.objectNode();
    ObjectNode outcome = row.putObject("outcome").put("taskKey", prepared.request().taskId());
    outcome.putObject("request").put("inputBase64", Base64.getEncoder().encodeToString(input))
        .put("schemaBase64", Base64.getEncoder().encodeToString(schema))
        .put("systemInstructions", prepared.request().systemInstructions());
    outcome.putObject("metadata").set("sourceMap", prepared.sourceMap().deepCopy());
    outcome.set("response", response.deepCopy());
    row.putObject("raw").put("status", "COMPLETE").put("actualBytes", raw.length)
        .put("schemaVersion", "ontology-raw-capture-v1").put("retentionLimitBytes", 8388608)
        .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(raw));
    return row;
  }

  private static ObjectNode materialField(Object fixture, String name) throws Exception {
    Method accessor = fixture.getClass().getDeclaredMethod(name);
    accessor.setAccessible(true);
    return (ObjectNode) accessor.invoke(fixture);
  }

  private static ObjectNode materialProposal(String taskKey, String direction) throws Exception {
    Method proposal = OntologyNativeSourceDirectionMaterialTest.class
        .getDeclaredMethod("directionProposal", String.class, String.class);
    proposal.setAccessible(true);
    return (ObjectNode) proposal.invoke(null, taskKey, direction);
  }

  private static ObjectNode invokeSourceDirectionSlice(SourceDirectionPair pair) throws Exception {
    Method method = OntologyReviewedComposition.class.getDeclaredMethod("sourceDirectionSlice",
        ObjectNode.class, ObjectNode.class, ObjectNode.class);
    method.setAccessible(true);
    try {
      return (ObjectNode) method.invoke(null, pair.wire(), pair.proposalRow(), pair.checkRow());
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw failure;
    }
  }

  private enum InvalidPair {
    NONE,
    ATOMIC_REJECT,
    OUTSIDE_DIRECTION,
    WRONG_AFTER_SHA,
    NON_CARDINALITY_ISSUE,
    BAD_EVIDENCE,
    POLICY_DRIFT,
    RAW_RESPONSE_DRIFT,
    UNANSWERED_DIRECTION
  }

  private record SourceDirectionPair(ObjectNode wire, ObjectNode proposalRow, ObjectNode checkRow,
      ObjectNode before, ObjectNode after, ObjectNode context, ObjectNode checkResponse, String atomRef) {}
}
