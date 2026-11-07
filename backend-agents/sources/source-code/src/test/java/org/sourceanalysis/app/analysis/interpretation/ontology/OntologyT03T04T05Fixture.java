package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

final class OntologyT03T04T05Fixture {
  static final String SOURCE_KEY = "snapshot-neutral";
  static final String PRIVATE_PATH = "src/main/java/neutral/Workflow.java";
  static final String SOURCE_SHA = "a".repeat(64);
  static final String JAVA_TEXT = "void execute() {\n  return;\n}\n";
  static final String BODYLESS_TEXT = "void inspect();";
  static final String SUPPORT_TEXT = "approval.threshold=3\n";
  static final String FRONTEND_TEXT =
      "function submit(application) { return callback(application); }\n";
  static final String XML_RESOURCE =
      "<mapper namespace=\"neutral.Mapper\">\n"
          + "  <resultMap id=\"base\"><id property=\"id\" column=\"id\"/></resultMap>\n"
          + "  <parameterMap id=\"params\"><parameter property=\"id\"/></parameterMap>\n"
          + "  <select id=\"load\"><choose><when test=\"approved\">SELECT id FROM item</when>"
          + "<otherwise>SELECT id FROM archive</otherwise></choose></select>\n"
          + "  <select id=\"iterate\"><foreach collection=\"ids\" item=\"id\">"
          + "SELECT id FROM item WHERE id = #{id}</foreach></select>\n"
          + "  <select id=\"unrelated\">SELECT id FROM audit</select>\n"
          + "</mapper>";
  static final String SHARED_XML =
      "<mapper namespace=\"neutral.Shared\"><sql id=\"common\">id</sql></mapper>";
  static final String HUGE_SIGNATURE = "private-signature-" + "x".repeat(120);
  static final String CONTROL_MARKER = "private-control-tree";
  static final String EXIT_MARKER = "private-exit-tree";
  static final String DIAGNOSTIC_MARKER = "private-diagnostic";
  static final String PAGE_AMBER = "page-amber";
  static final String PAGE_COBALT = "page-cobalt";

  static final ObjectMapper MAPPER = new ObjectMapper();
  static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  private OntologyT03T04T05Fixture() {}

  static ObjectNode object() {
    return MAPPER.createObjectNode();
  }

  static OntologyEvidenceCorpus corpus(ObjectNode... documents) {
    LinkedHashMap<String, JsonNode> entries = new LinkedHashMap<>();
    for (ObjectNode document : documents) {
      entries.put(document.path("entryId").asText(), document);
    }
    return new OntologyEvidenceCorpus(SOURCE_KEY, entries);
  }

  static OntologyProfile profile(long inputBytes, long outputBytes) {
    return profile(inputBytes, outputBytes, 1);
  }

  static OntologyProfile profile(long inputBytes, long outputBytes, int minimumCommonFeatures) {
    return new OntologyProfile(
        Set.of(), false, Set.of(), 1, 1, minimumCommonFeatures, 10, inputBytes, outputBytes);
  }

  static OntologyTaskManifest.SingletonTask singleton(String taskRef, String entryId) {
    return new OntologyTaskManifest.SingletonTask(
        taskRef, entryId, Set.of("METHOD:neutral.Workflow#execute"));
  }

  static OntologyTaskManifest.PairTask pair(String taskRef, String left, String right) {
    return new OntologyTaskManifest.PairTask(
        taskRef,
        left,
        right,
        4,
        4,
        1,
        Set.of("STATEMENT:shared"),
        Set.of("STATEMENT:shared"),
        Map.of("STATEMENT:shared", 1));
  }

  static ObjectNode javaEntry(String entryId) {
    return javaEntry(entryId, JAVA_TEXT);
  }

  static ObjectNode javaEntry(String entryId, String methodText) {
    ObjectNode entry = object().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");

    ObjectNode method = methods.addObject();
    method
        .put("methodKey", "neutral.Workflow#execute")
        .put("kind", "METHOD")
        .put("declaringType", "neutral.Workflow")
        .put("name", "execute")
        .put("signature", HUGE_SIGNATURE)
        .put("returnTypeText", "void")
        .put("bodyPresent", true);
    method.set(
        "source", source(PRIVATE_PATH, methodText, 1, 3, 0, methodText.length(), SOURCE_SHA));
    ObjectNode controls = method.putArray("controls").addObject();
    controls
        .put("kind", "IF")
        .put("expression", CONTROL_MARKER)
        .set("sourceRange", range(0, Math.min(methodText.length(), 5), 1, 1));
    ObjectNode exits = method.putArray("exits").addObject();
    exits
        .put("kind", "RETURN")
        .put("expression", EXIT_MARKER)
        .set("sourceRange", range(0, Math.min(methodText.length(), 6), 1, 1));

    ObjectNode bodyless = methods.addObject();
    bodyless
        .put("methodKey", "neutral.Workflow#inspect")
        .put("kind", "METHOD")
        .put("declaringType", "neutral.Workflow")
        .put("name", "inspect")
        .put("signature", BODYLESS_TEXT)
        .put("returnTypeText", "void")
        .put("bodyPresent", false);
    bodyless.set(
        "source",
        source(
            PRIVATE_PATH,
            BODYLESS_TEXT,
            4,
            4,
            methodText.length(),
            BODYLESS_TEXT.length(),
            SOURCE_SHA));

    ObjectNode calls = java.putArray("calls").addObject();
    calls
        .put("callKey", "call-unknown")
        .put("callerMethodKey", "neutral.Workflow#execute")
        .put("kind", "METHOD")
        .put("expression", "callback(application)")
        .put("resolution", "CANDIDATES")
        .put("resolutionDetail", "navigation returned multiple candidates");
    calls
        .putArray("targets")
        .addObject()
        .put("methodKey", "neutral.Callback#run")
        .put("expansion", "DECLARATION_ONLY")
        .put("reason", "candidate only");

    java.putArray("supportingSources")
        .addObject()
        .put("kind", "CONFIGURATION")
        .put("reason", "same snapshot supporting source")
        .set(
            "source",
            source(
                "config/neutral.properties",
                SUPPORT_TEXT,
                1,
                1,
                0,
                SUPPORT_TEXT.length(),
                SOURCE_SHA));
    java.putArray("hydrationReceipt")
        .addObject()
        .put("bodyRef", "actual-java-body")
        .put("status", "ACTUAL");
    java.putArray("diagnostics")
        .addObject()
        .put("code", "PARSER_NOTE")
        .put("path", PRIVATE_PATH)
        .put("message", DIAGNOSTIC_MARKER);
    java.putObject("nodeAst")
        .put("kind", "METHOD")
        .put("sourcePath", PRIVATE_PATH)
        .put("sourceSha256", SOURCE_SHA)
        .put("signature", HUGE_SIGNATURE);
    return entry;
  }

  static ObjectNode frontendEntry(String entryId, String pageName, String requestContext) {
    ObjectNode entry = object().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode frontend = entry.putObject("frontend");
    frontend.putObject("sourceInventory").put("inventoryRef", "inventory-neutral");
    frontend.putObject("frontendPublication").put("publicationRef", "frontend-neutral");

    ObjectNode unit = frontend.putArray("units").addObject();
    unit.put("sourceUnitId", "unit-shared")
        .put("path", "src/main/web/neutral.js")
        .put("sourceSha256", SOURCE_SHA)
        .put("sourceUnitKind", "CALLBACK")
        .put("text", FRONTEND_TEXT)
        .set("sourceUnitRange", range(0, FRONTEND_TEXT.length(), 1, 1));
    unit.put("pageName", pageName);

    frontend
        .putArray("requestUses")
        .addObject()
        .put("useRef", "request-use-" + entryId)
        .put("context", requestContext)
        .putArray("sourceUnitIds")
        .add("unit-shared");
    frontend
        .putArray("candidateRequestUses")
        .addObject()
        .put("useRef", "candidate-use-" + entryId)
        .put("context", "candidate-" + requestContext)
        .putArray("sourceUnitIds")
        .add("unit-shared");
    frontend
        .putArray("supportingSources")
        .addObject()
        .put("kind", "CALLBACK_SUPPORT")
        .put("reason", "supporting callback body")
        .set(
            "source",
            source(
                "src/main/web/support.js",
                SUPPORT_TEXT,
                1,
                1,
                0,
                SUPPORT_TEXT.length(),
                SOURCE_SHA));
    return entry;
  }

  static ObjectNode persistenceEntry(String entryId) {
    ObjectNode entry = object().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode persistence = entry.putObject("persistence");
    ObjectNode header = persistence.putObject("header");
    header.put("status", "ENABLED").put("sourceSnapshotId", "snapshot:" + "b".repeat(64));
    header.putObject("navigationPublication").put("publicationRef", "navigation-neutral");
    header.putArray("tools").addObject().put("name", "neutral-xml-reader").put("version", "1");

    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", "mapper/neutral.xml")
        .put("namespace", "neutral.Mapper")
        .put("rawSource", XML_RESOURCE)
        .putArray("dependencyResourcePaths")
        .add("mapper/shared.xml");
    persistence
        .withArray("resources")
        .addObject()
        .put("resourcePath", "mapper/shared.xml")
        .put("namespace", "neutral.Shared")
        .put("rawSource", SHARED_XML)
        .putArray("dependencyResourcePaths");

    ObjectNode statements = persistence.putArray("statements").addObject();
    statement(
        statements,
        "stmt-load",
        "load",
        xmlSelect("load", true),
        new String[][] {
          {"INCLUDE", "neutral.Shared.common", "RESOLVED"},
          {"RESULT_MAP_EXTENDS", "neutral.Mapper.base", "CYCLE_RETAINED"},
          {"PARAMETER_MAP", "neutral.Mapper.params", "RESOLVED"}
        });
    statements = persistence.withArray("statements").addObject();
    statement(
        statements,
        "stmt-iterate",
        "iterate",
        xmlSelect("iterate", false),
        new String[][] {
          {"INCLUDE", "neutral.Missing.common", "MISSING_EXPLICIT_GAP"},
          {"EXTERNAL_ENTITY", "neutral.external", "EXTERNAL_ENTITY_REJECTED"}
        });
    statements = persistence.withArray("statements").addObject();
    statement(statements, "stmt-unrelated", "unrelated", xmlElement("select"), new String[][] {});

    ObjectNode binding =
        persistence
            .putArray("bindings")
            .addObject()
            .put("javaInterfaceFqn", "neutral.Mapper")
            .put("methodKey", "neutral.Mapper#load")
            .put("methodSignature", "load(long)")
            .put("candidateNature", "DECLARATION");
    binding.putArray("parameters");
    binding
        .putArray("statementRefs")
        .addObject()
        .put("statementRef", "stmt-load")
        .put("databaseId", "default");
    binding.putArray("limitations").add("external entity rejected");
    persistence
        .putArray("sqlAnalyses")
        .addObject()
        .put("statementRef", "stmt-load")
        .put("analysisCopy", "SELECT id FROM item")
        .put("status", "PARTIAL")
        .put("reason", "dynamic SQL retained without execution proof")
        .putArray("transformations");
    persistence
        .putArray("diagnostics")
        .addObject()
        .put("code", "EXTERNAL_ENTITY_REJECTED")
        .put("subjectRef", "stmt-iterate")
        .put("detail", "external entity was not resolved");
    return entry;
  }

  static ObjectNode response(String taskRef, String taskKind, String marker) {
    ObjectNode response = fullEmptyResponse(taskRef, taskKind);
    ObjectNode unknown = response.withArray("unknowns").addObject();
    unknown
        .put("localId", "unknown-" + marker)
        .putNull("subjectRef")
        .put("question", marker)
        .put("reason", "unknown from full response");
    unknown.putArray("factRefs");
    unknown.putArray("limitations").add("nested marker " + marker);
    return response;
  }

  static ObjectNode validation(String taskRef) {
    return object()
        .put("taskRef", taskRef)
        .put("validationStatus", "COMPLETE")
        .put("status", "COMPLETE");
  }

  static ObjectNode fullEmptyResponse(String taskRef, String taskKind) {
    ObjectNode response = object().put("taskRef", taskRef);
    for (String field :
        new String[] {
          "evidenceSelections",
          "facts",
          "conditions",
          "sourceBindings",
          "valueStages",
          "businessCandidates",
          "typeAssessments",
          "quantityComparisons",
          "locationReviews",
          "valueSummaries",
          "correspondences",
          "amendments",
          "unknowns",
          "conflicts"
        }) response.putArray(field);
    ObjectNode ontology = response.putObject("ontology");
    for (String field :
        new String[] {
          "objectTypes",
          "identityCandidates",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics"
        }) ontology.putArray(field);
    response
        .putObject("scopeAssessment")
        .put("summary", "No supported business claim")
        .put("conclusion", "INSUFFICIENT_EVIDENCE")
        .putArray("limitations");
    return response;
  }

  static JsonNode canonical(ImmutableBytes bytes) {
    return CODEC.parseCanonical(bytes);
  }

  static ObjectNode visibleRequestObject(StructuredModelRequest request) {
    ObjectNode visible = object();
    visible.put("taskId", request.taskId());
    visible.put("taskKind", request.taskKind());
    visible.put("systemInstructions", request.systemInstructions());
    visible.put(
        "untrustedInputJson",
        new String(request.untrustedInputJson().copyToByteArray(), StandardCharsets.UTF_8));
    visible.put(
        "outputJsonSchema",
        new String(request.outputJsonSchema().copyToByteArray(), StandardCharsets.UTF_8));
    visible.put("maxOutputBytes", request.maxOutputBytes());
    return visible;
  }

  static String bodyForMaterial(ObjectNode input, String materialRef) {
    for (JsonNode material : input.path("materials")) {
      if (materialRef.equals(material.path("materialRef").asText())) {
        String bodyRef = material.path("bodyRef").asText();
        for (JsonNode body : input.path("bodies")) {
          if (bodyRef.equals(body.path("bodyRef").asText())) {
            return body.path("exactText").asText();
          }
        }
      }
    }
    throw new AssertionError("material has no body: " + materialRef);
  }

  static java.util.List<String> bodyTexts(JsonNode input) {
    java.util.List<String> texts = new java.util.ArrayList<>();
    input.path("bodies").forEach(body -> texts.add(body.path("exactText").asText()));
    return texts;
  }

  private static ObjectNode source(
      String path,
      String text,
      int startLine,
      int endLine,
      int startOffset,
      int length,
      String sha) {
    return object()
        .put("path", path)
        .put("startLine", startLine)
        .put("endLine", endLine)
        .put("startOffsetUtf16", startOffset)
        .put("lengthUtf16", length)
        .put("text", text)
        .put("sourceSha256", sha);
  }

  private static ObjectNode range(int startOffset, int length, int startLine, int endLine) {
    return object()
        .put("startOffsetUtf16", startOffset)
        .put("lengthUtf16", length)
        .put("startLine", startLine)
        .put("endLine", endLine);
  }

  private static void statement(
      ObjectNode statement,
      String statementRef,
      String statementId,
      ObjectNode xmlSubtree,
      String[][] dependencies) {
    statement
        .put("statementRef", statementRef)
        .put("resourceRef", "mapper/neutral.xml")
        .put("namespace", "neutral.Mapper")
        .put("statementId", statementId)
        .put("statementKind", "select")
        .put("databaseId", "default")
        .set("xmlSubtree", xmlSubtree);
    ArrayNode refs = statement.putArray("dependencyRefs");
    for (String[] dependency : dependencies) {
      refs.addObject()
          .put("kind", dependency[0])
          .put("reference", dependency[1])
          .put("resolution", dependency[2]);
    }
  }

  private static ObjectNode xmlSelect(String id, boolean choose) {
    ObjectNode select = xmlElement("select");
    select.with("attributes").put("id", id);
    if (choose) {
      ObjectNode chooseNode = xmlElement("choose");
      chooseNode.withArray("children").add(xmlElement("when")).add(xmlElement("otherwise"));
      select.withArray("children").add(chooseNode);
    } else {
      ObjectNode foreach = xmlElement("foreach");
      foreach.with("attributes").put("collection", "ids").put("item", "id");
      select.withArray("children").add(foreach);
    }
    return select;
  }

  private static ObjectNode xmlElement(String name) {
    ObjectNode node = object().put("kind", "ELEMENT").put("elementName", name);
    node.set("attributes", object());
    node.putNull("content");
    node.putArray("children");
    return node;
  }
}
