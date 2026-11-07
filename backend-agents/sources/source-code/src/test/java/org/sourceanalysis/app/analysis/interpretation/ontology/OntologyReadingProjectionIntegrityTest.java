package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyReadingProjectionIntegrityTest {
  private static final String FRONTEND_UNIT_TEXT = "reservation-form-000";
  private static final String FRONTEND_SOURCE_ID = "web/neutral.vue@sha:100:20:TEMPLATE";
  private static final String FRONTEND_PAGE_UNIT_REF = "web/neutral.vue:TEMPLATE:100:20";
  private static final String XML_SELECTED =
      "<select id=\"load\">SELECT id FROM item <include refid=\"neutral.Shared.common\"/></select>";
  private static final String XML_COMMON = "<sql id=\"common\">id</sql>";

  @Test
  void preservesEntryRouteHandlerAndExplicitMethodConditionMetadata() {
    ObjectNode entry = routeEntry("entry-route");
    OntologyReadingPacket packet = singlePacket("task-route", entry);
    PreparedOntologyRequest prepared = prepare(packet, "task-route", "route");
    ObjectNode input = packet.input();
    String untrusted =
        OntologyT03T04T05Fixture.visibleRequestObject(prepared.request())
            .path("untrustedInputJson")
            .asText();

    assertThat(input.path("task").path("taskRef").asText()).isEqualTo("task-route");
    assertThat(input.path("task").path("taskKind").asText()).isEqualTo("SINGLE_ENTRY");
    assertThat(input.path("task").path("entryRefs")).hasSize(1);
    assertThat(input.path("entries")).hasSize(1);
    assertThat(untrusted)
        .contains(
            "/reservations/issue",
            "NeutralController#issue",
            "EXPLICIT",
            "POST",
            "reservationId",
            "ReservationRequest")
        .doesNotContain("sourceRange", "startOffsetUtf16", OntologyT03T04T05Fixture.SOURCE_SHA);
  }

  @Test
  void registersWholeBodiesAndDeterministicallyRelatesEveryMaterialToItsOwnerUse() {
    ObjectNode first = ownerEntry("entry-owner-a", "context-A");
    ObjectNode second = ownerEntry("entry-owner-b", "context-B");
    OntologyReadingPacket packet =
        new OntologyReadingProjector()
            .project(
                OntologyT03T04T05Fixture.corpus(first, second),
                OntologyT03T04T05Fixture.pair("task-owners", "entry-owner-a", "entry-owner-b"));
    ObjectNode input = packet.input();

    assertThat(input.path("bodies").size()).isEqualTo(1);
    assertThat(input.path("materials").size()).isEqualTo(2);
    Set<String> materialRefs = new LinkedHashSet<>();
    Set<String> useRefs = new LinkedHashSet<>();
    for (JsonNode material : input.path("materials")) {
      String materialRef = material.path("materialRef").asText();
      materialRefs.add(materialRef);
      assertThat(material.path("bodyRef").asText()).isNotBlank();
      assertThat(material.path("entryRef").asText()).isNotBlank();
      assertThat(material.path("purpose").asText()).isNotBlank();
      assertThat(material.path("context").asText()).isNotBlank();

      boolean hasOwnerUse = false;
      for (JsonNode use : input.path("uses")) {
        if (materialRef.equals(use.path("materialRef").asText())) {
          hasOwnerUse = true;
          useRefs.add(use.path("useRef").asText());
          assertThat(use.path("entryRef").asText()).isNotBlank();
          assertThat(use.path("purpose").asText()).isNotBlank();
          assertThat(use.path("context").asText()).isNotBlank();
        }
      }
      assertThat(hasOwnerUse).as("material %s has an owner use", materialRef).isTrue();
    }
    assertThat(input.toString()).contains("context-A", "context-B");
    assertThat(packet.materialRefs()).containsExactlyInAnyOrderElementsOf(materialRefs);
    assertThat(packet.useRefs()).containsExactlyInAnyOrderElementsOf(useRefs);

    Set<String> locationIds = new LinkedHashSet<>();
    for (JsonNode location : input.path("sourceLocations")) {
      locationIds.add(location.path("locationRef").asText());
      assertThat(location.path("materialRef").asText()).isIn(materialRefs);
    }
    assertThat(packet.locationRefs()).containsExactlyInAnyOrderElementsOf(locationIds);
    assertThat(input.path("sourceLocations").toString()).contains("WHOLE_BODY");
  }

  @Test
  void projectsAbsoluteJavaRangesToRelativeExactMaterialLocations() {
    String body = "0123456789012345678901234567890123456789";
    ObjectNode entry = absoluteRangeEntry("entry-range", body);
    OntologyReadingPacket packet = singlePacket("task-range", entry);
    ObjectNode input = packet.input();
    String materialRef = input.path("materials").get(0).path("materialRef").asText();
    JsonNode saved = null;
    JsonNode wholeBody = null;
    for (JsonNode location : input.path("sourceLocations")) {
      if (!materialRef.equals(location.path("materialRef").asText())) {
        continue;
      }
      if ("SAVED_LEXICAL_RANGE".equals(location.path("navigationSupport").asText())) {
        saved = location;
      }
      if ("WHOLE_BODY".equals(location.path("navigationSupport").asText())) {
        wholeBody = location;
      }
    }

    assertThat(saved).isNotNull();
    assertThat(saved.path("startOffsetUtf16").asInt()).isEqualTo(12);
    assertThat(saved.path("lengthUtf16").asInt()).isEqualTo(9);
    assertThat(saved.path("savedKind").asText()).isEqualTo("IF");
    assertThat(saved.path("executionContext").asText())
        .isEqualTo(input.path("materials").get(0).path("executionContext").asText());
    assertThat(body.substring(12, 21)).isEqualTo("234567890");
    assertThat(wholeBody).isNotNull();
    assertThat(wholeBody.path("executionContext")).isEqualTo(saved.path("executionContext"));
    assertThat(wholeBody.path("startOffsetUtf16").asInt()).isEqualTo(0);
    assertThat(wholeBody.path("lengthUtf16").asInt()).isEqualTo(body.length());
    assertThat(input.toString())
        .doesNotContain(OntologyT03T04T05Fixture.CONTROL_MARKER, "private-control-tree");
  }

  @Test
  void aliasesFrontendPageUnitsByPathAndRangeWhilePreservingObservations() {
    ObjectNode entry = frontendAliasEntry("entry-frontend");
    OntologyReadingPacket packet = singlePacket("task-frontend", entry);
    ObjectNode input = packet.input();
    String pages = input.path("pageContexts").toString();

    assertThat(input.path("pageContexts")).hasSize(2);
    assertThat(pages)
        .contains("Reservation Issue", "category==='ISSUE'", "\"branch\":\"THEN\"")
        .doesNotContain(
            FRONTEND_SOURCE_ID,
            FRONTEND_PAGE_UNIT_REF,
            OntologyT03T04T05Fixture.SOURCE_SHA,
            "web/neutral.vue");
    for (JsonNode page : input.path("pageContexts")) {
      for (JsonNode unit : page.path("sourceUnits")) {
        assertThat(unit.path("unitRef").isMissingNode()).isTrue();
        String materialRef = unit.path("materialRef").asText();
        assertThat(materialRef).isNotBlank();
        assertThat(OntologyT03T04T05Fixture.bodyForMaterial(input, materialRef))
            .isEqualTo(FRONTEND_UNIT_TEXT);
      }
    }

    boolean requestUseFound = false;
    for (JsonNode use : input.path("uses")) {
      if ("FRONTEND_REQUEST".equals(use.path("role").asText())) {
        requestUseFound = true;
        assertThat(use.path("sourceUnitIds").toString()).doesNotContain(FRONTEND_SOURCE_ID);
        assertThat(use.path("materialRefs").size()).isGreaterThan(0);
      }
    }
    assertThat(requestUseFound).isTrue();
  }

  @Test
  void keepsSchemaTaskRefConstantAndDoesNotSerializeWholeSchemaInInstructions() {
    ObjectNode entry = OntologyT03T04T05Fixture.javaEntry("entry-schema");
    OntologyReadingPacket packet = singlePacket("task-schema", entry);
    PreparedOntologyRequest prepared = prepare(packet, "task-schema", "schema");
    JsonNode schema = prepared.schema();
    JsonNode requestSchema =
        OntologyT03T04T05Fixture.canonical(prepared.request().outputJsonSchema());
    String schemaId = schema.path("$id").asText();
    String instructions = prepared.request().systemInstructions();
    String visible = OntologyT03T04T05Fixture.visibleRequestObject(prepared.request()).toString();

    assertThat(schema).isEqualTo(requestSchema);
    assertThat(schema.path("properties").path("taskRef").path("const").asText())
        .isEqualTo("task-schema");
    assertThat(schema.path("properties").path("taskRef").path("const").asText())
        .isNotEqualTo("SINGLE_ENTRY");
    assertThat(schemaId).isNotBlank();
    assertThat(instructions).doesNotContain("\"$defs\"", schemaId);
    assertThat(visible).contains("\"outputJsonSchema\"");
    assertThat(count(visible, "\"outputJsonSchema\"")).isEqualTo(1);
  }

  @Test
  void fingerprintsSpecificMethodFragmentsAndCanonicalizesAllProfileSets() {
    ObjectNode entry = OntologyT03T04T05Fixture.javaEntry("entry-profile");
    OntologyReadingPacket packet = singlePacket("task-profile", entry);
    FirstRoundInputs firstRound = FirstRoundInputs.none();
    OntologyProfile first =
        profile(
            ordered("method-z", "method-a"),
            ordered("path-z", "path-a"),
            ordered("specific-z", "specific-a"));
    OntologyProfile reversed =
        profile(
            ordered("method-a", "method-z"),
            ordered("path-a", "path-z"),
            ordered("specific-a", "specific-z"));
    OntologyProfile changed =
        profile(
            ordered("method-z", "method-a"),
            ordered("path-z", "path-a"),
            ordered("specific-only-changed"));
    OntologyRequestFactory factory = new OntologyRequestFactory();

    PreparedOntologyRequest firstRequest = factory.prepare(packet, firstRound, first);
    PreparedOntologyRequest reversedRequest = factory.prepare(packet, firstRound, reversed);
    PreparedOntologyRequest changedRequest = factory.prepare(packet, firstRound, changed);

    assertThat(firstRequest.fingerprint()).isEqualTo(reversedRequest.fingerprint());
    assertThat(firstRequest.fingerprint()).isNotEqualTo(changedRequest.fingerprint());
  }

  @Test
  void projectsOnlySelectedXmlAndIncludeClosureWithMissingAndExternalGaps() {
    ObjectNode entry = secureXmlEntry("entry-xml");
    OntologyReadingPacket packet = singlePacket("task-xml", entry);
    ObjectNode input = packet.input();
    String text = input.toString();
    List<String> gapCodes = input.path("technicalGaps").findValuesAsText("code");

    assertThat(OntologyT03T04T05Fixture.bodyTexts(input)).contains(XML_SELECTED, XML_COMMON);
    assertThat(text)
        .contains(
            "stmt-load",
            "INCLUDE",
            "neutral.Shared.common",
            "MISSING_EXPLICIT_GAP",
            "EXTERNAL_ENTITY_REJECTED")
        .doesNotContain(
            "SECRET_UNRELATED_QUERY",
            "SECRET_UNRELATED_RESOURCE",
            "mapper/one.xml",
            "mapper/common.xml",
            "extra.xml",
            "eval(",
            "external entity content");
    assertThat(gapCodes)
        .contains("MISSING_EXPLICIT_GAP", "EXTERNAL_ENTITY_REJECTED")
        .doesNotContain("EXACT_PROJECTION_GAP");
  }

  private static OntologyReadingPacket singlePacket(String taskRef, ObjectNode entry) {
    return new OntologyReadingProjector()
        .project(
            OntologyT03T04T05Fixture.corpus(entry),
            OntologyT03T04T05Fixture.singleton(taskRef, entry.path("entryId").asText()));
  }

  private static PreparedOntologyRequest prepare(
      OntologyReadingPacket packet, String taskRef, String marker) {
    return new OntologyRequestFactory()
        .prepare(
            packet, FirstRoundInputs.none(), OntologyT03T04T05Fixture.profile(2_000_000, 100_000));
  }

  private static ObjectNode routeEntry(String entryId) {
    ObjectNode entry = baseEntry(entryId);
    ObjectNode metadata = entry.putObject("entry");
    metadata.put("route", "/reservations/issue");
    metadata.put("handlerFqn", "NeutralController#issue");
    metadata.putObject("methodCondition").put("kind", "EXPLICIT").putArray("methods").add("POST");
    ArrayNode parameterNames = metadata.putArray("parameterNames");
    parameterNames.add("reservationId");
    metadata.put("typeCondition", "ReservationRequest");
    return entry;
  }

  private static ObjectNode ownerEntry(String entryId, String context) {
    ObjectNode entry = baseEntry(entryId);
    ObjectNode metadata = entry.putObject("entry");
    metadata.put("ownerContext", context);
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");
    ObjectNode method = methods.addObject();
    method.put("methodKey", "neutral.Workflow#execute");
    method.put("kind", "METHOD");
    method.put("declaringType", "neutral.Workflow");
    method.put("name", "execute");
    method.put("bodyPresent", true);
    method.put("purpose", "workflow-body");
    method.put("context", context);
    ObjectNode source =
        source(
            "src/main/java/neutral/Workflow.java",
            "shared-owner-body",
            0,
            "shared-owner-body".length());
    method.set("source", source);
    return entry;
  }

  private static ObjectNode absoluteRangeEntry(String entryId, String body) {
    ObjectNode entry = baseEntry(entryId);
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");
    ObjectNode method = methods.addObject();
    method.put("methodKey", "neutral.Workflow#execute");
    method.put("kind", "METHOD");
    method.put("declaringType", "neutral.Workflow");
    method.put("name", "execute");
    method.put("bodyPresent", true);
    ObjectNode methodSource =
        source("src/main/java/neutral/Workflow.java", body, 100, body.length());
    method.set("source", methodSource);
    ArrayNode controls = method.putArray("controls");
    ObjectNode control = controls.addObject();
    control.put("kind", "IF");
    control.put("expression", OntologyT03T04T05Fixture.CONTROL_MARKER);
    ObjectNode controlRange = range(112, 9);
    control.set("sourceRange", controlRange);
    return entry;
  }

  private static ObjectNode frontendAliasEntry(String entryId) {
    ObjectNode entry = baseEntry(entryId);
    ObjectNode frontend = entry.putObject("frontend");
    ArrayNode units = frontend.putArray("units");
    ObjectNode unit = units.addObject();
    unit.put("sourceUnitId", FRONTEND_SOURCE_ID);
    unit.put("path", "web/neutral.vue");
    unit.put("sourceSha256", OntologyT03T04T05Fixture.SOURCE_SHA);
    unit.put("sourceUnitKind", "TEMPLATE");
    unit.put("text", FRONTEND_UNIT_TEXT);
    ObjectNode unitRange = range(100, 20);
    unit.set("sourceUnitRange", unitRange);
    addPage(frontend, "page-amber");
    addPage(frontend, "page-cobalt");
    ArrayNode requestUses = frontend.putArray("requestUses");
    ObjectNode requestUse = requestUses.addObject();
    requestUse.put("useRef", "request-use-frontend");
    requestUse.put("context", "reservation issue");
    ArrayNode sourceUnitIds = requestUse.putArray("sourceUnitIds");
    sourceUnitIds.add(FRONTEND_SOURCE_ID);
    return entry;
  }

  private static void addPage(ObjectNode frontend, String pageName) {
    ArrayNode pages = frontend.withArray("pageContexts");
    ObjectNode page = pages.addObject();
    page.put("pageName", pageName);
    ArrayNode sourceUnits = page.putArray("sourceUnits");
    ObjectNode sourceUnit = sourceUnits.addObject();
    sourceUnit.put("unitRef", FRONTEND_PAGE_UNIT_REF);
    sourceUnit.put("sourcePath", "web/neutral.vue");
    sourceUnit.put("sourceSha256", OntologyT03T04T05Fixture.SOURCE_SHA);
    sourceUnit.put("sourceUnitKind", "TEMPLATE");
    ObjectNode sourceRange = range(100, 20);
    sourceUnit.set("sourceUnitRange", sourceRange);
    ObjectNode actualArguments = page.putObject("actualArguments");
    actualArguments.put("businessName", "Reservation Issue");
    ArrayNode conditions = page.putArray("requestConditions");
    ObjectNode condition = conditions.addObject();
    condition.put("expression", "category==='ISSUE'");
    condition.put("branch", "THEN");
  }

  private static ObjectNode secureXmlEntry(String entryId) {
    ObjectNode entry = baseEntry(entryId);
    ObjectNode persistence = entry.putObject("persistence");
    ArrayNode resources = persistence.putArray("resources");
    addResource(
        resources,
        "mapper/one.xml",
        "neutral.Mapper",
        "<mapper namespace=\"neutral.Mapper\">"
            + XML_SELECTED
            + "<select id=\"unrelated\">SECRET_UNRELATED_QUERY</select></mapper>");
    addResource(
        resources,
        "mapper/common.xml",
        "neutral.Shared",
        "<mapper namespace=\"neutral.Shared\">" + XML_COMMON + "</mapper>");
    addResource(
        resources,
        "extra.xml",
        "neutral.Extra",
        "<mapper namespace=\"neutral.Extra\"><select id=\"extra\">SECRET_UNRELATED_RESOURCE</select></mapper>");

    ArrayNode statements = persistence.putArray("statements");
    ObjectNode statement = statements.addObject();
    statement.put("statementRef", "stmt-load");
    statement.put("resourceRef", "mapper/one.xml");
    statement.put("namespace", "neutral.Mapper");
    statement.put("statementId", "load");
    statement.put("statementKind", "select");
    statement.put("databaseId", "default");
    ObjectNode subtree = OntologyT03T04T05Fixture.object();
    subtree.put("kind", "ELEMENT");
    subtree.put("elementName", "select");
    ObjectNode attributes = subtree.putObject("attributes");
    attributes.put("id", "load");
    statement.set("xmlSubtree", subtree);
    ArrayNode dependencies = statement.putArray("dependencyRefs");
    dependency(dependencies, "INCLUDE", "neutral.Shared.common", "RESOLVED");
    dependency(dependencies, "INCLUDE", "neutral.Missing.common", "MISSING_EXPLICIT_GAP");
    dependency(dependencies, "EXTERNAL_ENTITY", "neutral.external", "EXTERNAL_ENTITY_REJECTED");

    ArrayNode diagnostics = persistence.putArray("diagnostics");
    ObjectNode missing = diagnostics.addObject();
    missing.put("code", "MISSING_EXPLICIT_GAP");
    missing.put("subjectRef", "neutral.Missing.common");
    ObjectNode external = diagnostics.addObject();
    external.put("code", "EXTERNAL_ENTITY_REJECTED");
    external.put("subjectRef", "neutral.external");
    return entry;
  }

  private static void addResource(
      ArrayNode resources, String path, String namespace, String rawSource) {
    ObjectNode resource = resources.addObject();
    resource.put("resourcePath", path);
    resource.put("namespace", namespace);
    resource.put("rawSource", rawSource);
  }

  private static void dependency(
      ArrayNode dependencies, String kind, String reference, String resolution) {
    ObjectNode dependency = dependencies.addObject();
    dependency.put("kind", kind);
    dependency.put("reference", reference);
    dependency.put("resolution", resolution);
  }

  private static ObjectNode baseEntry(String entryId) {
    ObjectNode entry = OntologyT03T04T05Fixture.object();
    entry.put("entryId", entryId);
    entry.put("sourceKey", OntologyT03T04T05Fixture.SOURCE_KEY);
    return entry;
  }

  private static ObjectNode source(String path, String text, int startOffset, int length) {
    ObjectNode source = OntologyT03T04T05Fixture.object();
    source.put("path", path);
    source.put("startOffsetUtf16", startOffset);
    source.put("lengthUtf16", length);
    source.put("text", text);
    source.put("sourceSha256", OntologyT03T04T05Fixture.SOURCE_SHA);
    return source;
  }

  private static ObjectNode range(int startOffset, int length) {
    ObjectNode range = OntologyT03T04T05Fixture.object();
    range.put("startOffsetUtf16", startOffset);
    range.put("lengthUtf16", length);
    return range;
  }

  private static OntologyProfile profile(
      Set<String> methods, Set<String> paths, Set<String> specific) {
    return new OntologyProfile(methods, false, paths, 1, 1, 1, 10, 2_000_000, 100_000, specific);
  }

  private static Set<String> ordered(String... values) {
    LinkedHashSet<String> result = new LinkedHashSet<>();
    for (String value : values) {
      result.add(value);
    }
    return result;
  }

  private static int count(String value, String needle) {
    int count = 0;
    int offset = 0;
    while ((offset = value.indexOf(needle, offset)) >= 0) {
      count++;
      offset += needle.length();
    }
    return count;
  }
}
