package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyScopedLiveMaterialTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TASK_REF = "task:synthetic-live-reading";
  private static final String SCOPE_REF = "scope:synthetic";
  private static final String QUESTION_REF = "question:device-meaning";
  private static final String RECORD_REF = "record:device";
  private static final String UNIT_REF = "unit:device-definition";
  private static final String PRIVATE_MARKER = "private-prepared-packet";

  @Test
  void eachStageBuildsItsConfiguredRequestWithoutLeakingPrivateBinding() throws Exception {
    List<StageCase> stages =
        List.of(
            new StageCase(
                "READ",
                "ONTOLOGY_SCOPED_READ",
                "ontology-scoped-relation-material-v2",
                "基于第一版本体和固定业务范围核对业务",
                "逐固定业务问题回答保留、有限提案、缺文或未决"),
            new StageCase(
                "CORRECT",
                "ONTOLOGY_SCOPED_CORRECTION",
                "scoped-atomic-correction-material-v2",
                "基于第一版本体和固定业务范围核对业务",
                "输入给出准确错误、目标、允许面向和正确兄弟"),
            new StageCase(
                "CHECK",
                "ONTOLOGY_SCOPED_CHECK",
                "scoped-atomic-review-material-v2",
                "基于第一版本体和固定业务范围核对业务",
                "这是独立请求，不能因提案自称正确或引文存在就接受"));

    for (StageCase stage : stages) {
      ObjectNode input = input(stage.stage());
      OntologyRefinementInput.PreparedRead prepared = prepare(stage.stage(), input, sourceMap(stage.stage()));
      StructuredModelRequest request = prepared.request();
      ObjectNode presentedInput = requestInput(request);

      assertThat(request.taskKind()).isEqualTo(stage.taskKind());
      assertThat(request.systemInstructions())
          .contains(stage.commonPromptAnchor(), stage.stagePromptAnchor(), "按封闭Schema和固定问题/陈述菜单填写");
      assertThat(presentedInput).isEqualTo(prepared.input());
      assertThat(presentedInput.path("schemaVersion").asText()).isEqualTo(stage.materialVersion());
      assertThat(presentedInput.path("taskRef").asText()).isEqualTo(TASK_REF);
      assertThat(presentedInput.toString())
          .doesNotContain(
              "scopedReadingTask",
              "taskKey",
              "modelConfiguration",
              "protocolVersion",
              PRIVATE_MARKER,
              "scoped-live-v1",
              "luna",
              "reasoningEffort",
              "serviceTier");
      ObjectNode liveTask = (ObjectNode) prepared.sourceMap().path("scopedReadingTask");
      assertThat(liveTask.path("taskKey").asText()).isEqualTo(TASK_REF);
      assertThat(liveTask.path("stage").asText()).isEqualTo(stage.stage());
      assertThat(liveTask.path("scopeRef").asText()).isEqualTo(SCOPE_REF);
      assertThat(liveTask.path("scopeTaskRefs").isArray()).isTrue();
      assertThat(liveTask.path("scopeTaskRefs").toString()).isEqualTo("[\"" + TASK_REF + "\"]");
      assertThat(liveTask.path("protocolVersion").asText()).isEqualTo("scoped-live-v1");
      assertThat(liveTask.path("modelConfiguration").path("model").asText()).isEqualTo("luna");
      assertThat(liveTask.path("modelConfiguration").path("reasoningEffort").asText())
          .isEqualTo("low");
      assertThat(liveTask.path("modelConfiguration").path("serviceTier").asText())
          .isEqualTo("fast");
      assertThat(liveTask.path("modelConfiguration").path("fastMode").asBoolean()).isTrue();
    }
  }

  @Test
  void readAndCorrectionResponsesParseWithTheirTypedVersions() {
    for (String stage : List.of("READ", "CORRECT")) {
      OntologyRefinementInput.PreparedRead prepared = prepare(stage, input(stage), sourceMap(stage));
      ObjectNode answer = proposalResponse(stage);

      assertThat(parse(prepared, answer)).isEqualTo(answer);
    }
  }

  @Test
  void readResponseMustCoverExactlyThePreparedQuestions() {
    OntologyRefinementInput.PreparedRead prepared = prepare("READ", input("READ"), sourceMap("READ"));
    ObjectNode omitted = proposalResponse("READ");
    ((ObjectNode) omitted.path("questionAnswers")).remove(QUESTION_REF);

    assertThatThrownBy(() -> parse(prepared, omitted)).isInstanceOf(IllegalArgumentException.class);

    ObjectNode extra = proposalResponse("READ");
    ((ObjectNode) extra.path("questionAnswers")).set("question:unrequested", questionAnswer());

    assertThatThrownBy(() -> parse(prepared, extra)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void proposedRecordFieldMustTargetAnAllowedRecordAndField() {
    OntologyRefinementInput.PreparedRead prepared = prepare("READ", input("READ"), sourceMap("READ"));
    ObjectNode unknownTarget = proposalResponse("READ");
    statement(unknownTarget).put("targetRef", "record:unknown");

    assertThatThrownBy(() -> parse(prepared, unknownTarget)).isInstanceOf(IllegalArgumentException.class);

    ObjectNode forbiddenField = proposalResponse("READ");
    statement(forbiddenField).put("field", "source");

    assertThatThrownBy(() -> parse(prepared, forbiddenField)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void privatePreparedPacketCannotBeAddedToModelInput() {
    ObjectNode input = input("READ");
    input.putObject("privatePreparedPacket").put(PRIVATE_MARKER, "never model-visible");

    assertThatThrownBy(() -> prepare("READ", input, sourceMap("READ")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void checkRequestBindsTheActualProposalAndParserRequiresExactAtomKeys() throws Exception {
    ObjectNode input = input("CHECK");
    ObjectNode proposal = (ObjectNode) input.path("actualProposal");
    String atomRef = input.path("atoms").path(0).path("atomRef").asText();
    OntologyRefinementInput.PreparedRead prepared = prepare("CHECK", input, sourceMap("CHECK"));
    ObjectNode sentInput = requestInput(prepared.request());
    ObjectNode checkAnswer = reviewResponse();

    assertThat(sentInput.path("actualProposal")).isEqualTo(proposal);
    assertThat(sentInput.path("atoms").path(0).path("atomRef").asText()).isEqualTo(atomRef);
    assertThat(parse(prepared, checkAnswer)).isEqualTo(checkAnswer);

    ObjectNode omittedAtom = reviewResponse();
    ((ObjectNode) omittedAtom.path("atomicReviews")).remove(atomRef);
    assertThatThrownBy(() -> parse(prepared, omittedAtom)).isInstanceOf(IllegalArgumentException.class);

    ObjectNode extraAtom = reviewResponse();
    ((ObjectNode) extraAtom.path("atomicReviews")).set("atom:unrequested", atomicReview());
    assertThatThrownBy(() -> parse(prepared, extraAtom)).isInstanceOf(IllegalArgumentException.class);

    ObjectNode omittedInputAtom = input("CHECK");
    ((ArrayNode) omittedInputAtom.path("atoms")).removeAll();
    assertThatThrownBy(() -> prepare("CHECK", omittedInputAtom, sourceMap("CHECK")))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode driftedInputAtom = input("CHECK");
    ((ObjectNode) driftedInputAtom.path("atoms").get(0).path("value")).put("mode", "REUSE_EXISTING");
    assertThatThrownBy(() -> prepare("CHECK", driftedInputAtom, sourceMap("CHECK")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void checkCanReviewProposalFromDistinctReadingJob() {
    ObjectNode input = input("CHECK");
    ObjectNode binding = sourceMap("CHECK");
    String checkTask = "task:independent-check";
    input.put("taskRef", checkTask);
    ((ObjectNode) binding.path("scopedReadingTask")).put("taskKey", checkTask);
    OntologyRefinementInput.PreparedRead prepared = prepare("CHECK", input, binding);
    ObjectNode answer = reviewResponse().put("taskRef", checkTask);

    assertThat(input.path("actualProposal").path("taskRef").asText()).isEqualTo(TASK_REF);
    assertThat(parse(prepared, answer)).isEqualTo(answer);
  }

  static ObjectNode input(String stage) {
    String materialVersion =
        switch (stage) {
          case "READ" -> "ontology-scoped-relation-material-v2";
          case "CORRECT" -> "scoped-atomic-correction-material-v2";
          case "CHECK" -> "scoped-atomic-review-material-v2";
          default -> throw new IllegalArgumentException("unknown stage: " + stage);
        };
    ObjectNode input =
        OntologyReviewedCompositionTest.N.objectNode()
            .put("schemaVersion", materialVersion)
            .put("taskRef", TASK_REF)
            .put("scopeRef", SCOPE_REF)
            .put("sourceBasis", "synthetic-source-basis");
    input.putArray("records")
        .addObject()
        .put("recordRef", RECORD_REF)
        .put("category", "objects")
        .putObject("value")
        .put("name", "Device")
        .put("meaning", "A synthetic tracked device");
    input.putArray("questions")
        .addObject()
        .put("questionRef", QUESTION_REF)
        .putArray("targetRefs")
        .add(RECORD_REF);
    ObjectNode question = (ObjectNode) input.path("questions").get(0);
    question.putArray("requestedFacets").add("meaning");
    question.putArray("operationRefs");
    question.put("problem", "Confirm the meaning from the supplied source unit.");
    input.putArray("acceptedRecords");
    input.putArray("allowedChanges")
        .addObject()
        .put("recordRef", RECORD_REF)
        .putArray("fields")
        .add("meaning");
    ((ObjectNode) input.path("allowedChanges").get(0)).putArray("statementKinds").add("RECORD_FIELD");
    input.putArray("sourceUnits")
        .addObject()
        .put("sourceRef", "source:device-definition")
        .put("text", "Device meaning is established by its registered identifier.");
    input.putArray("codeUnits")
        .addObject()
        .put("unitRef", UNIT_REF)
        .put("sourceRef", "source:device-definition")
        .put("startLine", 1)
        .put("endLine", 1);
    input.putArray("sourceMenu");

    if ("CORRECT".equals(stage)) {
      input.set("priorProposal", proposalResponse("READ"));
      input.putArray("errors");
      input.putArray("lockedRecordRefs");
    } else if ("CHECK".equals(stage)) {
      ObjectNode proposal = proposalResponse("CORRECT");
      input.set("actualProposal", proposal);
      input.set("atoms", atomsForProposal(proposal));
    }
    return input;
  }

  static ObjectNode sourceMap(String stage) {
    ObjectNode sourceMap = OntologyReviewedCompositionTest.N.objectNode();
    ObjectNode liveTask =
        sourceMap
            .putObject("scopedReadingTask")
            .put("taskKey", TASK_REF)
            .put("stage", stage)
            .put("scopeRef", SCOPE_REF)
            .put("protocolVersion", "scoped-live-v1");
    liveTask.putArray("scopeTaskRefs").add(TASK_REF);
    liveTask
        .putObject("modelConfiguration")
        .put("model", "luna")
        .put("reasoningEffort", "low")
        .put("serviceTier", "fast")
        .put("fastMode", true);
    return sourceMap;
  }

  private static ObjectNode proposalResponse(String stage) {
    String responseVersion =
        "READ".equals(stage)
            ? "ontology-scoped-relation-response-v2"
            : "scoped-atomic-correction-response-v2";
    ObjectNode answer =
        OntologyReviewedCompositionTest.N.objectNode()
            .put("schemaVersion", responseVersion)
            .put("taskRef", TASK_REF);
    answer.set("questionAnswers", OntologyReviewedCompositionTest.N.objectNode());
    ((ObjectNode) answer.path("questionAnswers")).set(QUESTION_REF, questionAnswer());
    return answer;
  }

  private static ObjectNode questionAnswer() {
    ObjectNode answer = OntologyReviewedCompositionTest.N.objectNode().put("outcome", "PROPOSE");
    answer
        .putArray("items")
        .addObject()
        .put("mode", "NEW_STATEMENT")
        .set("statement", statementValue());
    answer.putArray("missingSources");
    return answer;
  }

  private static ObjectNode statementValue() {
    ObjectNode statement =
        OntologyReviewedCompositionTest.N.objectNode()
            .put("kind", "RECORD_FIELD")
            .put("targetRef", RECORD_REF)
            .put("field", "meaning")
            .put("value", "A tracked device identifier")
            .put("scope", "Within the selected synthetic source unit");
    statement.putArray("evidence")
        .addObject()
        .put("unitRef", UNIT_REF)
        .put("startLine", 1)
        .put("endLine", 1);
    return statement;
  }

  private static ObjectNode statement(ObjectNode answer) {
    return
        (ObjectNode)
            answer.path("questionAnswers").path(QUESTION_REF).path("items").get(0).path("statement");
  }

  private static ObjectNode reviewResponse() {
    String atomRef = input("CHECK").path("atoms").path(0).path("atomRef").asText();
    ObjectNode answer =
        OntologyReviewedCompositionTest.N.objectNode()
            .put("schemaVersion", "scoped-atomic-review-response-v2")
            .put("taskRef", TASK_REF);
    answer.set("atomicReviews", OntologyReviewedCompositionTest.N.objectNode());
    ((ObjectNode) answer.path("atomicReviews")).set(atomRef, atomicReview());
    answer.set("unansweredRequirements", OntologyReviewedCompositionTest.N.objectNode());
    ((ObjectNode) answer.path("unansweredRequirements")).putArray(QUESTION_REF);
    return answer;
  }

  private static ObjectNode atomicReview() {
    ObjectNode review =
        OntologyReviewedCompositionTest.N.objectNode()
            .put("decision", "ACCEPT")
            .put("reason", "The bounded statement is supported by the selected source.");
    review.putArray("evidence")
        .addObject()
        .put("unitRef", UNIT_REF)
        .put("startLine", 1)
        .put("endLine", 1);
    return review;
  }

  private static ArrayNode atomsForProposal(ObjectNode proposal) {
    ArrayNode atoms = OntologyReviewedCompositionTest.N.arrayNode();
    String proposalHash = sha256(JSON.encodeCanonical(proposal));
    ObjectNode questionAnswers = (ObjectNode) proposal.path("questionAnswers");
    questionAnswers
        .fieldNames()
        .forEachRemaining(
            questionRef -> {
              String escapedQuestionRef = escapeJsonPointerToken(questionRef);
              JsonNode items = questionAnswers.path(questionRef).path("items");
              for (int index = 0; index < items.size(); index++) {
                String pointer = "/questionAnswers/" + escapedQuestionRef + "/items/" + index;
                ArrayNode hashInput = OntologyReviewedCompositionTest.N.arrayNode();
                hashInput.add(proposalHash);
                hashInput.add(pointer);
                ObjectNode atom =
                    atoms
                        .addObject()
                        .put("atomRef", "atom:" + sha256(JSON.encodeCanonical(hashInput)))
                        .put("questionRef", questionRef)
                        .put("pointer", pointer);
                atom.set("value", items.get(index).deepCopy());
              }
            });
    return atoms;
  }

  private static String escapeJsonPointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static String sha256(ImmutableBytes bytes) {
    try {
      return
          HexFormat.of()
              .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.copyToByteArray()));
    } catch (NoSuchAlgorithmException exception) {
      throw new AssertionError("SHA-256 must be available", exception);
    }
  }

  private static ObjectNode requestInput(StructuredModelRequest request) {
    JsonNode parsed = JSON.parseStrictJson(request.untrustedInputJson());
    assertThat(parsed).isInstanceOf(ObjectNode.class);
    return (ObjectNode) parsed;
  }

  private static OntologyRefinementInput.PreparedRead prepare(
      String stage, ObjectNode input, ObjectNode sourceMap) {
    try {
      return (OntologyRefinementInput.PreparedRead)
          OntologyRefinementMaterial.class
              .getMethod("prepareScopedLive", String.class, ObjectNode.class, ObjectNode.class)
              .invoke(null, stage, input, sourceMap);
    } catch (NoSuchMethodException exception) {
      throw new AssertionError("scoped live material preparation missing", exception);
    } catch (InvocationTargetException exception) {
      throw propagate(exception.getCause());
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError(exception);
    }
  }

  private static ObjectNode parse(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode answer) {
    try {
      return (ObjectNode)
          OntologyRefinementMaterial.class
              .getMethod(
                  "parseScopedLive",
                  OntologyRefinementInput.PreparedRead.class,
                  ImmutableBytes.class)
              .invoke(null, prepared, JSON.encodeCanonical(answer));
    } catch (NoSuchMethodException exception) {
      throw new AssertionError("scoped live response parser missing", exception);
    } catch (InvocationTargetException exception) {
      throw propagate(exception.getCause());
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError(exception);
    }
  }

  private static RuntimeException propagate(Throwable cause) {
    if (cause instanceof RuntimeException runtimeException) return runtimeException;
    if (cause instanceof Error error) throw error;
    return new IllegalStateException(cause);
  }

  private record StageCase(
      String stage,
      String taskKind,
      String materialVersion,
      String commonPromptAnchor,
      String stagePromptAnchor) {}
}
