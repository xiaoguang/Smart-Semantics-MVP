package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

final class OntologyValidationFixture {
  static final ObjectMapper JSON = new ObjectMapper();
  static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  static final String SOURCE_KEY = "ontology-validation-neutral";
  static final String ENTRY_ID = "entry-inventory-reservation";
  static final String TASK_REF = "ontology-single-inventory-reservation";
  static final String SOURCE_SHA = "b".repeat(64);
  static final String BODY =
      "void reserve(int requested) {\n"
          + "  int available = stock - reserved;\n"
          + "  if (available >= requested) {\n"
          + "    reserved = reserved + requested;\n"
          + "  }\n"
          + "}\n";

  record PreparedCase(
      OntologyTaskManifest.SingletonTask task,
      OntologyReadingPacket packet,
      PreparedOntologyRequest prepared) {}

  private OntologyValidationFixture() {}

  static PreparedCase preparedCase() {
    ObjectNode document = sourceDocument();
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(ENTRY_ID, document);
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(SOURCE_KEY, entries);
    OntologyTaskManifest.SingletonTask task =
        new OntologyTaskManifest.SingletonTask(
            TASK_REF, ENTRY_ID, Set.of("METHOD:inventory.Reservation#reserve"));
    OntologyReadingPacket packet = new OntologyReadingProjector().project(corpus, task);
    OntologyProfile profile =
        new OntologyProfile(Set.of(), false, Set.of(), 1, 1, 1, 10, 1_000_000, 1_000_000);
    PreparedOntologyRequest prepared =
        new OntologyRequestFactory().prepare(packet, FirstRoundInputs.none(), profile);
    if (packet.materialRefs().isEmpty() || packet.useRefs().size() < 2) {
      throw new AssertionError("fixture must expose materials and two distinct uses");
    }
    if (packet.locationRefs().size() < 2) {
      throw new AssertionError("fixture must expose saved control/source locations");
    }
    return new PreparedCase(task, packet, prepared);
  }

  static ObjectNode validResponse(PreparedCase c) {
    ObjectNode response = JSON.createObjectNode();
    response.put("taskRef", c.task().taskRef());
    for (String name : OntologyWireContract.ROOT_ARRAYS) {
      response.putArray(name);
    }
    ObjectNode ontology = response.putObject("ontology");
    for (String name : OntologyWireContract.ONTOLOGY_CATEGORIES) {
      ontology.putArray(name);
    }
    response
        .putObject("scopeAssessment")
        .put("summary", "The supplied evidence is preserved without a semantic acceptance claim.")
        .put("conclusion", "INSUFFICIENT_EVIDENCE")
        .putArray("limitations");

    String materialRef = materialForFirstLocation(c.packet());
    String useRef = first(c.packet().useRefs());
    String locationRef = first(c.packet().locationRefs());
    String quote = bodyForMaterial(c.packet().input(), materialRef);

    ObjectNode selection = response.withArray("evidenceSelections").addObject();
    selection
        .put("selectionRef", "selection-body")
        .put("materialRef", materialRef)
        .put("useRef", useRef)
        .put("locationRef", locationRef)
        .put("quote", quote)
        .put("context", "The complete saved source body is included for exact evidence recovery.");

    ObjectNode fact = response.withArray("facts").addObject();
    fact.put("factRef", "fact-body")
        .put("evidenceSelectionRef", "selection-body")
        .put("observation", "The saved reservation implementation is available for review.")
        .putArray("limitations");

    for (String location : c.packet().locationRefs()) {
      ObjectNode review = response.withArray("locationReviews").addObject();
      review
          .put("locationRef", location)
          .put("decision", "CONTEXT")
          .putArray("effectKinds")
          .add("UNKNOWN");
      review.putArray("readBindings");
      review.putArray("writeBindings");
      review.putArray("quantityRefs");
      review.putArray("conditionRefs");
      review.put("executionContext", executionContext(c, location));
      review.putArray("orderingClaims");
      review.put("explanation", "The location is registered and awaits semantic review.");
    }
    return response;
  }

  static String executionContext(PreparedCase c, String ref) {
    for (JsonNode location : c.packet().input().path("sourceLocations")) {
      if (ref.equals(location.path("locationRef").asText()))
        return location.path("executionContext").asText();
    }
    throw new AssertionError("missing location " + ref);
  }

  static OntologyValidationReport validate(PreparedCase c, ObjectNode response) {
    return new OntologyResultValidator().validate(c.prepared(), bytes(response));
  }

  static ImmutableBytes bytes(ObjectNode value) {
    return CODEC.encodeCanonical(value);
  }

  static ImmutableBytes bytes(String value) {
    return ImmutableBytes.copyOf(value.getBytes(StandardCharsets.UTF_8));
  }

  static void assertCode(OntologyValidationReport report, String code) {
    org.assertj.core.api.Assertions.assertThat(report.codes())
        .as(report.toJson().toString())
        .contains(code);
  }

  static ObjectNode candidateResponse(PreparedCase c) {
    ObjectNode response = validResponse(c);
    String use = first(c.packet().useRefs());
    String location = first(c.packet().locationRefs());

    ObjectNode candidate = response.withArray("businessCandidates").addObject();
    candidate
        .put("candidateRef", "candidate-reservation")
        .put("observedName", "reservation")
        .put("observationRole", "CURRENT");
    idArray(candidate, "locationRefs", location);
    ArrayNode uses = candidate.putArray("useRefs");
    for (String ref : c.packet().useRefs()) uses.add(ref);
    candidate.putArray("typeConditions");
    candidate.putArray("availableIdentity").add("reservationId");
    candidate.putArray("behavior").add("reserves inventory");
    idArray(candidate, "factRefs", "fact-body");
    candidate.putArray("limitations");

    ObjectNode assessment = response.withArray("typeAssessments").addObject();
    assessment
        .put("candidateRef", "candidate-reservation")
        .put("reviewedBusinessName", "Reservation")
        .put("candidateDisposition", "RETAINED")
        .put("modelingDecision", "ENTITY");
    assessment.set(
        "definitionRef", taskScoped(c.task().taskRef(), "objectTypes", "object-reservation"));
    assessment.putNull("mergeIntoCandidateRef");
    assessment.putArray("conditionRefs");
    assessment.putArray("behaviorDifferences");
    assessment.put("reason", "The candidate has a concrete implementation responsibility.");
    idArray(assessment, "factRefs", "fact-body");
    addObjectType(response, c, "object-reservation", "candidate-reservation", use);
    return response;
  }

  static ObjectNode taskScoped(String taskRef, String category, String localId) {
    return JSON.createObjectNode()
        .put("taskRef", taskRef)
        .put("category", category)
        .put("localId", localId);
  }

  static void addObjectType(
      ObjectNode response, PreparedCase c, String objectId, String candidateRef, String useRef) {
    ObjectNode object = response.with("ontology").withArray("objectTypes").addObject();
    object
        .put("localId", objectId)
        .put("name", "Reservation")
        .put("meaning", "A reservation of inventory")
        .put("nature", "BUSINESS_INTERPRETATION");
    idArray(object, "useRefs", useRef);
    object.putArray("conditionRefs");
    idArray(object, "factRefs", "fact-body");
    object.putArray("limitations");
    object
        .put("businessThing", "reservation")
        .put("responsibility", "Tracks reserved inventory")
        .put("instanceHandling", "One persisted reservation record per reservation instance")
        .put("modelingKind", "ENTITY")
        .putNull("baseObjectRef");
    object.putArray("typeDiscriminators");
    idArray(object, "candidateRefs", candidateRef);
  }

  static void addRelation(
      ObjectNode response,
      String relationId,
      String sourceObject,
      String targetObject,
      String sourceCandidate) {
    ObjectNode relation = response.with("ontology").withArray("relations").addObject();
    relation
        .put("localId", relationId)
        .put("name", "reservation source")
        .put("meaning", "A reservation points to its inventory source")
        .put("nature", "BUSINESS_INTERPRETATION");
    relation.putArray("useRefs");
    relation.putArray("conditionRefs");
    idArray(relation, "factRefs", "fact-body");
    relation.putArray("limitations");
    relation
        .put("sourceObjectRef", sourceObject)
        .put("targetObjectRef", targetObject)
        .put("sourceCandidateRef", sourceCandidate)
        .putNull("targetCandidateRef")
        .put("direction", "reservation-to-inventory")
        .put("carrier", "inventoryId")
        .put("mechanism", "persisted reference")
        .put("optional", true);
    ObjectNode cardinality = relation.putObject("cardinality");
    cardinality.put("minimum", "0").put("maximum", "many");
    cardinality.putArray("basisRefs").add("fact-body");
  }

  static void addBinding(
      ObjectNode response,
      PreparedCase c,
      String bindingRef,
      String expression,
      String scope,
      String kind) {
    ObjectNode binding = response.withArray("sourceBindings").addObject();
    binding
        .put("localId", bindingRef)
        .put("materialRef", materialForFirstLocation(c.packet()))
        .put("useRef", first(c.packet().useRefs()))
        .put("expression", expression)
        .putNull("declarationRef")
        .put("scope", scope)
        .put("bindingKind", kind);
    idArray(binding, "factRefs", "fact-body");
  }

  static ObjectNode expression(String operator, ObjectNode... operands) {
    ObjectNode expression = JSON.createObjectNode().put("operator", operator);
    ArrayNode array = expression.putArray("operands");
    for (ObjectNode operand : operands) array.add(operand);
    expression.putNull("resultBindingRef");
    expression.putArray("conditionRefs");
    expression.putNull("sourceExpression");
    expression.putNull("gap");
    return expression;
  }

  static ObjectNode bindingOperand(String ref) {
    return JSON.createObjectNode().put("kind", "BINDING").put("bindingRef", ref);
  }

  static ObjectNode measureOperand(String ref) {
    return JSON.createObjectNode().put("kind", "MEASURE").put("measureRef", ref);
  }

  static void addMeasure(
      ObjectNode response,
      String measureId,
      ObjectNode formula,
      List<String> sourceBindings,
      List<String> directInputs,
      List<String> selfBindings,
      String useRef) {
    ObjectNode measure = response.with("ontology").withArray("measures").addObject();
    measure
        .put("localId", measureId)
        .put("name", "reserved amount")
        .put("meaning", "The amount used by the reservation calculation")
        .put("nature", "SOURCE_IMPLEMENTATION");
    idArray(measure, "useRefs", useRef);
    measure.putArray("conditionRefs");
    idArray(measure, "factRefs", "fact-body");
    measure.putArray("limitations");
    measure.putArray("objectRefs");
    measure.put("role", "amount");
    idArray(measure, "sourceBindingRefs", sourceBindings.toArray(String[]::new));
    measure.set("expression", formula);
    idArray(measure, "selfBindingRefs", selfBindings.toArray(String[]::new));
    idArray(measure, "directInputBindings", directInputs.toArray(String[]::new));
    idArray(measure, "stageRefs", "stage-total");
    measure
        .put("granularity", "reservation")
        .put("aggregation", "SUM")
        .put("timeContext", "reservation execution")
        .put("unit", "inventory-unit")
        .put("conversion", "none recorded")
        .put("nullHandling", "not established")
        .put("defaultHandling", "not established")
        .put("rounding", "not established")
        .put("postProcessing", "none recorded");
    measure.put("deduplication", "none recorded");
    measure.putArray("filterConditionRefs");
    measure.putArray("joinRelationRefs");
    measure.putArray("observationExitRefs");
  }

  static void addValueStage(ObjectNode response, PreparedCase c, String bindingRef, String useRef) {
    ObjectNode stage = response.withArray("valueStages").addObject();
    stage
        .put("localId", "stage-total")
        .put("bindingRef", bindingRef)
        .put("useRef", useRef)
        .put("executionContext", executionContext(c, first(c.packet().locationRefs())))
        .putArray("applicableConditionRefs");
    ArrayNode locations = stage.putArray("effectLocationRefs");
    for (JsonNode location : c.packet().input().path("sourceLocations")) {
      if (materialForFirstLocation(c.packet()).equals(location.path("materialRef").asText()))
        locations.add(location.path("locationRef").asText());
    }
    stage.put("observationKind", "ASSIGNMENT");
    idArray(stage, "factRefs", "fact-body");
  }

  static void addSummary(ObjectNode response) {
    ObjectNode summary = response.withArray("valueSummaries").addObject();
    summary
        .put("quantityRef", "measure-total")
        .put("staticStatus", "COMPLETE_WITHIN_PROVIDED_SCOPE")
        .put("summary", "The saved expression is represented with its explicit inputs.");
    idArray(summary, "sourceFactRefs", "fact-body");
    idArray(summary, "stageRefs", "stage-total");
    summary.putArray("staticGaps");
    summary.putArray("runtimeUnknowns").add("runtime inventory state");
  }

  static ObjectNode quantityResponse(PreparedCase c) {
    ObjectNode response = validResponse(c);
    String use = first(c.packet().useRefs());
    addBinding(response, c, "bind-available", "available", "LOCAL", "LOCAL");
    addBinding(response, c, "bind-requested", "requested", "LOCAL", "LOCAL");
    ObjectNode formula =
        expression("ADD", bindingOperand("bind-available"), bindingOperand("bind-requested"));
    addMeasure(
        response,
        "measure-total",
        formula,
        List.of("bind-available", "bind-requested"),
        List.of("bind-available", "bind-requested"),
        List.of(),
        use);
    addValueStage(response, c, "bind-available", use);
    addSummary(response);
    return response;
  }

  static void addMetric(
      ObjectNode response, String metricId, String operator, String left, String right) {
    ObjectNode metric = response.with("ontology").withArray("metrics").addObject();
    metric
        .put("localId", metricId)
        .put("name", metricId)
        .put("meaning", "A proposed comparison metric")
        .put("nature", "ANALYSIS_PROPOSAL")
        .put("businessQuestion", "How do the two reservation quantities compare?")
        .put("metricNature", "ANALYSIS_PROPOSAL");
    metric.putArray("useRefs");
    metric.putArray("conditionRefs");
    metric.putArray("factRefs").add("fact-body");
    metric.putArray("limitations");
    metric.set("expression", expression(operator, measureOperand(left), measureOperand(right)));
    idArray(metric, "operandRefs", left, right);
    idArray(metric, "measureRefs", left, right);
    metric.putArray("dimensionRefs");
    metric
        .put("granularity", "reservation")
        .put("scope", "same reservation")
        .put("unit", "inventory-unit");
    metric.putArray("filterConditionRefs");
    metric.put("timeContext", "same reservation execution");
    metric.putArray("boundaries").add("comparison is limited to the supplied quantities");
    metric.putArray("comparisonRefs");
  }

  static void addQuantityComparison(ObjectNode response) {
    addMetric(response, "metric-difference", "SUBTRACT", "measure-total", "measure-other");
    addMetric(response, "metric-ratio", "DIVIDE", "measure-total", "measure-other");
    ObjectNode comparison = response.withArray("quantityComparisons").addObject();
    comparison
        .put("localId", "comparison-total-other")
        .put("leftQuantityRef", "measure-total")
        .put("rightQuantityRef", "measure-other");
    comparison.putArray("conditionRefs");
    quantityDecision(comparison.putObject("difference"), "metric-difference");
    quantityDecision(comparison.putObject("ratio"), "metric-ratio");
    idArray(comparison, "factRefs", "fact-body");
    comparison.putArray("limitations");
  }

  static void quantityDecision(ObjectNode decision, String metricRef) {
    decision
        .put("decision", "ANALYSIS_PROPOSAL")
        .put("metricRef", metricRef)
        .put("reason", "The two measures are explicitly compared in the supplied scope.");
    decision.putArray("boundaries").add("zero denominator requires separate review");
  }

  static void addCondition(ObjectNode response, String id, String operator, int operandCount) {
    ObjectNode condition = response.withArray("conditions").addObject();
    condition.put("localId", id).put("combinator", "NOT").putArray("childConditionRefs");
    condition.putArray("factRefs");
    ArrayNode uses = condition.putArray("useRefs");
    uses.add(response.path("evidenceSelections").get(0).path("useRef").asText());
    ObjectNode[] operands = new ObjectNode[operandCount];
    for (int i = 0; i < operandCount; i++) {
      operands[i] = JSON.createObjectNode().put("kind", "CONSTANT").put("value", "true");
    }
    condition.set("expression", expression(operator, operands));
  }

  static void addOrderingClaim(
      ObjectNode response,
      String from,
      String to,
      String relation,
      String guard,
      String context,
      String iterationBoundary) {
    ObjectNode review = null;
    for (JsonNode node : response.withArray("locationReviews")) {
      if (from.equals(node.path("locationRef").asText())) review = (ObjectNode) node;
    }
    if (review == null) throw new AssertionError("unknown source location: " + from);
    ObjectNode claim = review.withArray("orderingClaims").addObject();
    claim
        .put("fromLocationRef", from)
        .put("toLocationRef", to)
        .put("relation", relation)
        .put("executionContext", context);
    if (guard == null) claim.putNull("guard");
    else claim.put("guard", guard);
    claim.putArray("basisRefs").add("fact-body");
    if (iterationBoundary == null) claim.putNull("iterationBoundary");
    else claim.put("iterationBoundary", iterationBoundary);
  }

  static List<String> locations(PreparedCase c) {
    return new ArrayList<>(c.packet().locationRefs());
  }

  static String first(Set<String> values) {
    if (values.isEmpty()) throw new AssertionError("expected a non-empty reference catalog");
    return values.iterator().next();
  }

  private static String materialForFirstLocation(OntologyReadingPacket packet) {
    JsonNode input = packet.input();
    for (JsonNode location : input.path("sourceLocations")) {
      String material = location.path("materialRef").asText();
      if (!material.isBlank() && packet.materialRefs().contains(material)) return material;
    }
    return first(packet.materialRefs());
  }

  private static String bodyForMaterial(JsonNode input, String materialRef) {
    String bodyRef = "";
    for (JsonNode material : input.path("materials")) {
      if (materialRef.equals(material.path("materialRef").asText())) {
        bodyRef = material.path("bodyRef").asText();
      }
    }
    for (JsonNode body : input.path("bodies")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body.path("exactText").asText();
    }
    throw new AssertionError("material does not resolve to a body: " + materialRef);
  }

  private static void idArray(ObjectNode parent, String field, String... values) {
    ArrayNode array = parent.putArray(field);
    for (String value : values) array.add(value);
  }

  private static ObjectNode sourceDocument() {
    ObjectNode entry =
        JSON.createObjectNode().put("entryId", ENTRY_ID).put("sourceKey", SOURCE_KEY);
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");
    ObjectNode method = methods.addObject();
    method
        .put("methodKey", "inventory.Reservation#reserve")
        .put("kind", "METHOD")
        .put("declaringType", "inventory.Reservation")
        .put("name", "reserve")
        .put("signature", "reserve(int)")
        .put("returnTypeText", "void")
        .put("bodyPresent", true);
    method.set(
        "source", source("src/main/java/inventory/Reservation.java", BODY, 1, 7, 0, BODY.length()));
    ArrayNode controls = method.putArray("controls");
    ObjectNode control = controls.addObject();
    control.put("kind", "IF").put("expression", "available >= requested");
    control.set("sourceRange", range(BODY.indexOf("if ("), 25, 3, 3));
    ArrayNode exits = method.putArray("exits");
    ObjectNode exit = exits.addObject();
    exit.put("kind", "RETURN").put("expression", "return");
    exit.set("sourceRange", range(BODY.lastIndexOf("}"), 1, 6, 6));
    java.putArray("calls");
    ArrayNode supporting = java.putArray("supportingSources");
    ObjectNode support = supporting.addObject();
    support.put("kind", "CONFIGURATION").put("reason", "saved inventory configuration");
    support.set(
        "source", source("config/inventory.properties", "inventory.enabled=true\n", 1, 1, 0, 23));
    java.putArray("hydrationReceipt")
        .addObject()
        .put("bodyRef", "actual-reservation-body")
        .put("status", "ACTUAL");
    java.putArray("diagnostics")
        .addObject()
        .put("code", "PARSER_NOTE")
        .put("path", "Reservation.java")
        .put("message", "saved fixture");
    java.putObject("nodeAst")
        .put("kind", "METHOD")
        .put("sourcePath", "Reservation.java")
        .put("sourceSha256", SOURCE_SHA)
        .put("signature", "reserve(int)");

    ObjectNode frontend = entry.putObject("frontend");
    frontend.putObject("sourceInventory").put("inventoryRef", "inventory-source");
    frontend.putObject("frontendPublication").put("publicationRef", "inventory-frontend");
    ObjectNode unit = frontend.putArray("units").addObject();
    unit.put("sourceUnitId", "unit-reservation")
        .put("path", "src/main/web/reservation.js")
        .put("sourceSha256", SOURCE_SHA)
        .put("sourceUnitKind", "CALLBACK")
        .put("text", "function reserve(request) { return request; }\n")
        .put("pageName", "reservation");
    unit.set("sourceUnitRange", range(0, unit.path("text").asText().length(), 1, 1));
    ArrayNode requestUses = frontend.putArray("requestUses");
    ObjectNode currentUse = requestUses.addObject();
    currentUse.put("useRef", "request-use-" + ENTRY_ID).put("context", "reservation-current");
    currentUse.putArray("sourceUnitIds").add("unit-reservation");
    ObjectNode sourceUse = requestUses.addObject();
    sourceUse.put("useRef", "request-use-source-" + ENTRY_ID).put("context", "reservation-source");
    sourceUse.putArray("sourceUnitIds").add("unit-reservation");
    frontend
        .putArray("candidateRequestUses")
        .addObject()
        .put("useRef", "candidate-use-" + ENTRY_ID)
        .put("context", "candidate-reservation")
        .putArray("sourceUnitIds")
        .add("unit-reservation");
    frontend
        .putArray("supportingSources")
        .addObject()
        .put("kind", "CALLBACK_SUPPORT")
        .put("reason", "saved callback source")
        .set("source", source("src/main/web/support.js", "function support() {}\n", 1, 1, 0, 22));

    ObjectNode persistence = entry.putObject("persistence");
    ObjectNode header = persistence.putObject("header");
    header.put("status", "ENABLED").put("sourceSnapshotId", "snapshot:" + SOURCE_SHA);
    header.putObject("navigationPublication").put("publicationRef", "navigation-inventory");
    ArrayNode tools = header.putArray("tools");
    ObjectNode tool = tools.addObject();
    tool.put("name", "neutral-xml-reader").put("version", "1");
    ArrayNode resources = persistence.putArray("resources");
    ObjectNode resource = resources.addObject();
    resource
        .put("resourcePath", "mapper/inventory.xml")
        .put("namespace", "inventory.Mapper")
        .put(
            "rawSource",
            "<mapper namespace=\"inventory.Mapper\"><select id=\"reserve\">SELECT id FROM inventory</select></mapper>");
    resource.putArray("dependencyResourcePaths");
    ArrayNode statements = persistence.putArray("statements");
    ObjectNode statement = statements.addObject();
    statement
        .put("statementRef", "stmt-reserve")
        .put("resourceRef", "mapper/inventory.xml")
        .put("namespace", "inventory.Mapper")
        .put("statementId", "reserve")
        .put("statementKind", "select")
        .put("databaseId", "default");
    ObjectNode xml = JSON.createObjectNode().put("kind", "ELEMENT").put("elementName", "select");
    xml.putObject("attributes").put("id", "reserve");
    xml.putNull("content");
    xml.putArray("children");
    statement.set("xmlSubtree", xml);
    statement.putArray("dependencyRefs");
    persistence.putArray("bindings");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static ObjectNode source(
      String path, String text, int startLine, int endLine, int startOffset, int length) {
    return JSON.createObjectNode()
        .put("path", path)
        .put("startLine", startLine)
        .put("endLine", endLine)
        .put("startOffsetUtf16", startOffset)
        .put("lengthUtf16", length)
        .put("text", text)
        .put("sourceSha256", SOURCE_SHA);
  }

  private static ObjectNode range(int startOffset, int length, int startLine, int endLine) {
    return JSON.createObjectNode()
        .put("startOffsetUtf16", startOffset)
        .put("lengthUtf16", length)
        .put("startLine", startLine)
        .put("endLine", endLine);
  }
}
