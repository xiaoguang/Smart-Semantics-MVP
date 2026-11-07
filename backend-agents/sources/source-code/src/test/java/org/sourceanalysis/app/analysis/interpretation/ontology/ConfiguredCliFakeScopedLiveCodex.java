package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Child-process Codex responder for configured v37 read-only scopes with empty proposals. */
public final class ConfiguredCliFakeScopedLiveCodex {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String INPUT_MARKER = "结构化输入：\n";
  private static final String SCHEMA_MARKER = "\n\n只返回与提供 JSON Schema";

  private ConfiguredCliFakeScopedLiveCodex() {}

  public static void main(String[] arguments) throws Exception {
    if (arguments.length != 3) {
      throw new IllegalArgumentException("fake scoped-live Codex requires schema, output, and prompt files");
    }
    JsonNode schema = JSON.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(Path.of(arguments[0]))));
    String prompt = Files.readString(Path.of(arguments[2]), StandardCharsets.UTF_8);
    ObjectNode input = structuredInput(prompt);
    String schemaVersion = requiredConst(schema, "schemaVersion");
    String taskRef = requiredConst(schema, "taskRef");
    if (!taskRef.equals(input.path("taskRef").asText())) throw invalid("taskRef differs from structured input");

    ObjectNode response;
    if ("ontology-scoped-relation-response-v3".equals(schemaVersion)) {
      if (!"ontology-scoped-relation-material-v3".equals(input.path("schemaVersion").asText())
          || !input.path("allowedChanges").isArray() || !input.path("allowedChanges").isEmpty()) {
        throw invalid("READ helper accepts only read-only v3 material");
      }
      response = emptyRead(taskRef, input);
    } else if ("scoped-atomic-review-response-v3".equals(schemaVersion)) {
      if (!"scoped-atomic-review-material-v3".equals(input.path("schemaVersion").asText())
          || !input.path("atoms").isArray() || !input.path("atoms").isEmpty()) {
        throw invalid("CHECK helper accepts only empty v3 atom sets");
      }
      response = emptyCheck(taskRef, input);
    } else {
      throw invalid("unsupported scoped-live v3 response schema");
    }
    Files.write(Path.of(arguments[1]), JSON.encodeCanonical(response).copyToByteArray());
  }

  private static ObjectNode structuredInput(String prompt) {
    int start = prompt.lastIndexOf(INPUT_MARKER);
    int end = prompt.lastIndexOf(SCHEMA_MARKER);
    if (start < 0 || end <= start + INPUT_MARKER.length()) throw invalid("structured prompt envelope missing");
    JsonNode input = JSON.parseStrictJson(ImmutableBytes.copyOf(prompt.substring(start + INPUT_MARKER.length(), end)
        .getBytes(StandardCharsets.UTF_8)));
    if (!(input instanceof ObjectNode object)) throw invalid("structured input must be an object");
    return object;
  }

  private static String requiredConst(JsonNode schema, String field) {
    JsonNode value = schema.path("properties").path(field).path("const");
    if (!value.isTextual() || value.asText().isBlank()) throw invalid("response schema identity missing");
    return value.asText();
  }

  private static ObjectNode emptyRead(String taskRef, ObjectNode input) {
    ObjectNode response = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-scoped-relation-response-v3").put("taskRef", taskRef);
    ObjectNode answers = response.putObject("questionAnswers");
    for (JsonNode question : input.path("questions")) {
      String questionRef = question.path("questionRef").asText();
      if (questionRef.isBlank() || answers.has(questionRef)) throw invalid("invalid questionRef");
      ObjectNode answer = answers.putObject(questionRef).put("outcome", "UNRESOLVED");
      answer.putArray("items");
      answer.putArray("missingSources");
    }
    if (answers.isEmpty()) throw invalid("read-only scope requires a registered question");
    return response;
  }

  private static ObjectNode emptyCheck(String taskRef, ObjectNode input) {
    ObjectNode response = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "scoped-atomic-review-response-v3").put("taskRef", taskRef);
    response.putObject("atomicReviews");
    ObjectNode unanswered = response.putObject("unansweredRequirements");
    Set<String> seen = new LinkedHashSet<>();
    for (JsonNode question : input.path("questions")) {
      String questionRef = question.path("questionRef").asText();
      if (questionRef.isBlank() || !seen.add(questionRef)) throw invalid("invalid questionRef");
      unanswered.putArray(questionRef);
    }
    if (seen.isEmpty()) throw invalid("check requires the registered question set");
    return response;
  }

  private static IllegalArgumentException invalid(String reason) {
    return new IllegalArgumentException("configured fake scoped-live response invalid: " + reason);
  }
}
