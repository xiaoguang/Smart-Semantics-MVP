package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyCompactReadingTest {
  @Test
  void projectsBusinessMetadataAndKeepsTechnicalEvidenceOnlyInPrivateSourceMap() {
    ObjectNode entry = baseEntry("entry-metadata");
    ObjectNode metadata = entry.putObject("entry");
    metadata.put("route", "/records/process");
    metadata.put("method", "POST");
    metadata.put("handlerFqn", "neutral.Handler#process");
    metadata.putObject("methodCondition").put("kind", "EXPLICIT").putArray("methods").add("POST");
    metadata.putArray("parameterNames").add("recordId");
    metadata.put("typeCondition", "NeutralRecord");
    metadata.put("pageBusinessPurpose", "process a record");
    metadata.put("sourceRefs", "private-source-refs");
    metadata.put("header", "private-header");
    metadata.put("upstream", "private-upstream");
    metadata.put("sourceBasis", "private-source-basis");
    metadata.put("artifactId", "private-artifact-id");
    metadata.put("controls", "private-controls");
    metadata.put("schemaProducer", "private-schema-producer");
    metadata.put("rawAST", "private-raw-ast");
    entry.put("limitations", "private-root-limitations");
    entry.putArray("diagnostics").addObject().put("detail", "private-root-diagnostic");

    OntologyReadingPacket packet = project("task-metadata", entry);
    PreparedOntologyRequest prepared = prepare(packet);
    JsonNode projected = packet.input().path("entries").get(0).path("metadata");
    String modelInput = visible(prepared).path("untrustedInputJson").asText();

    assertThat(projected.path("route").asText()).isEqualTo("/records/process");
    assertThat(projected.path("method").asText()).isEqualTo("POST");
    assertThat(projected.path("handlerFqn").asText()).isEqualTo("neutral.Handler#process");
    assertThat(projected.path("methodCondition").path("kind").asText()).isEqualTo("EXPLICIT");
    assertThat(projected.path("parameterNames").toString()).contains("recordId");
    assertThat(projected.path("typeCondition").asText()).isEqualTo("NeutralRecord");
    assertThat(projected.path("pageBusinessPurpose").asText()).isEqualTo("process a record");
    assertThat(modelInput)
        .doesNotContain(
            "private-source-refs",
            "private-header",
            "private-upstream",
            "private-source-basis",
            "private-artifact-id",
            "private-controls",
            "private-schema-producer",
            "private-raw-ast",
            "private-root-limitations",
            "private-root-diagnostic");

    JsonNode original =
        packet.sourceMap().path("originalEntries").path("entry-metadata").path("originalEvidence");
    assertThat(original).isEqualTo(entry);
    assertThat(original.toString()).contains("private-root-diagnostic", "private-raw-ast");
  }

  @Test
  void retainsFullBodiesSavedRangesAndDistinctCallUsesWhileKeepingLocationTracePrivate() {
    String body = "void execute() { int amount = 0; amount = amount + 1 + 1; }\n";
    ObjectNode entry = callAndRangeEntry("entry-locations", body);
    OntologyReadingPacket packet = project("task-locations", entry);
    ObjectNode input = packet.input();
    String materialRef = input.path("materials").get(0).path("materialRef").asText();
    int savedStart = body.indexOf("amount = amount");
    int savedLength = "amount = amount".length();
    boolean savedFound = false;
    boolean wholeBodyFound = false;

    for (JsonNode location : input.path("sourceLocations")) {
      if (!materialRef.equals(location.path("materialRef").asText())) continue;
      if ("SAVED_LEXICAL_RANGE".equals(location.path("navigationSupport").asText())) {
        savedFound = true;
        assertThat(location.path("startOffsetUtf16").asInt()).isEqualTo(savedStart);
        assertThat(location.path("lengthUtf16").asInt()).isEqualTo(savedLength);
        assertThat(location.path("savedKind").asText()).isEqualTo("IF");
      }
      if ("WHOLE_BODY".equals(location.path("navigationSupport").asText())) {
        wholeBodyFound = true;
        assertThat(location.path("startOffsetUtf16").asInt()).isZero();
        assertThat(location.path("lengthUtf16").asInt()).isEqualTo(body.length());
      }
    }

    assertThat(savedFound).isTrue();
    assertThat(wholeBodyFound).isTrue();
    assertThat(OntologyT03T04T05Fixture.bodyForMaterial(input, materialRef)).isEqualTo(body);
    assertThat(input.path("bodies")).hasSize(1);
    assertThat(input.path("valueReadingTasks")).hasSize(1);

    Set<String> callRefs = new LinkedHashSet<>();
    Set<String> purposes = new LinkedHashSet<>();
    for (JsonNode call : input.path("calls")) {
      callRefs.add(call.path("callRef").asText());
      assertThat(call.path("callerMethodRef").asText()).isNotBlank();
      assertThat(call.path("resolution").asText()).isEqualTo("CANDIDATES");
      assertThat(call.path("targets").get(0).path("targetMethodRef").asText()).isNotBlank();
      assertThat(call.path("targets").get(0).path("candidateState").asText())
          .isEqualTo("CANDIDATE");
      purposes.add(call.path("purpose").asText());
    }
    assertThat(callRefs).hasSize(2);
    assertThat(purposes).containsExactlyInAnyOrder("read-use", "write-use");

    int callUseCount = 0;
    for (JsonNode use : input.path("uses")) {
      if ("JAVA_CALL".equals(use.path("role").asText())) callUseCount++;
    }
    assertThat(callUseCount).isEqualTo(2);
    assertThat(input.toString())
        .doesNotContain(
            "private-arguments-ast",
            "private-navigation-diagnostic",
            "private-long-signature",
            "private-chained-return-tree");

    Set<String> publicLocations = refs(input.path("sourceLocations"));
    Set<String> privateLocations =
        refs(packet.sourceMap().path("valueNavigation").path("locations"));
    assertThat(privateLocations).containsExactlyInAnyOrderElementsOf(publicLocations);
  }

  @Test
  void storesProvidedReferenceCatalogsOnceInSchemaDefsAndRejectsWrongReferences() {
    OntologyReadingPacket packet =
        project("task-schema-catalog", minimalJavaEntry("entry-schema-catalog"));
    PreparedOntologyRequest prepared = prepare(packet);
    JsonNode schema = prepared.schema();

    assertCatalogDefinition(schema, packet.materialRefs());
    assertCatalogDefinition(schema, packet.useRefs());
    assertCatalogDefinition(schema, packet.locationRefs());
    assertCatalogDefinition(schema, packet.declarationRefs());
    assertThat(schema.at("/properties/evidenceSelections/items/properties/materialRef").has("enum"))
        .isFalse();
    assertThat(schema.at("/properties/evidenceSelections/items/properties/useRef").has("enum"))
        .isFalse();
    assertThat(schema.at("/properties/locationReviews/items/properties/locationRef").has("enum"))
        .isFalse();

    String materialRef = packet.materialRefs().iterator().next();
    String useRef = packet.useRefs().iterator().next();
    String locationRef = packet.locationRefs().iterator().next();
    ObjectNode valid =
        OntologyT03T04T05Fixture.fullEmptyResponse("task-schema-catalog", "SINGLE_ENTRY");
    valid
        .withArray("evidenceSelections")
        .addObject()
        .put("selectionRef", "selection-1")
        .put("materialRef", materialRef)
        .put("useRef", useRef)
        .put("locationRef", locationRef)
        .put("quote", "exact evidence")
        .put("context", "neutral context");

    var validator =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schema);
    assertThat(validator.validate(valid)).isEmpty();

    ObjectNode invalid = valid.deepCopy();
    ((ObjectNode) invalid.withArray("evidenceSelections").get(0))
        .put("materialRef", "provided-but-wrong");
    assertThat(validator.validate(invalid)).isNotEmpty();
  }

  @Test
  void keepsSafeFullCodeDefaultsWhileRetainingArithmeticAndDistinctBindingHints() {
    ObjectNode entry = baseEntry("entry-values");
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");
    String findBody = "void find(int id) { return store.get(id); }\n";
    String calculationBody =
        "void calculate() { BigDecimal amount = BigDecimal.ZERO; amount = amount.add(BigDecimal.valueOf(2)); amount = amount.multiply(BigDecimal.valueOf(3)); amount = BigDecimal.ZERO; }\n";
    addMethod(methods, "neutral.Calculator#find", "find", findBody);
    addMethod(methods, "neutral.Calculator#calculate", "calculate", calculationBody);

    String scriptBody =
        "function update() { let amount = 0; amount = config.amount; form.amount = amount; form.amount = form.amount * 2; amount = 0; }\n";
    ObjectNode frontend = entry.putObject("frontend");
    ObjectNode unit = frontend.putArray("units").addObject();
    unit.put("sourceUnitId", "unit-values")
        .put("path", "src/main/web/neutral.js")
        .put("sourceUnitKind", "SCRIPT")
        .put("text", scriptBody)
        .set("sourceUnitRange", range(0, scriptBody.length()));

    OntologyReadingPacket packet = project("task-values", entry);
    ObjectNode input = packet.input();
    String findRef = materialForBody(input, findBody);
    String calculationRef = materialForBody(input, calculationBody);
    String scriptRef = materialForBody(input, scriptBody);
    Set<String> scriptKinds = new LinkedHashSet<>();
    boolean calculationTaskFound = false;
    int findTaskCount = 0;

    for (JsonNode task : input.path("valueReadingTasks")) {
      String materialRef = task.path("materialRef").asText();
      String hint = task.path("bindingHint").asText();
      assertThat(task.path("seedRef").asText()).isNotBlank();
      assertThat(task.path("locationRefs")).isNotEmpty();
      if (findRef.equals(materialRef)) findTaskCount++;
      if (calculationRef.equals(materialRef) && hint.contains("amount"))
        calculationTaskFound = true;
      if (scriptRef.equals(materialRef)) {
        if (hint.startsWith("JAVASCRIPT_VARIABLE:")) scriptKinds.add("JAVASCRIPT_VARIABLE");
        if (hint.startsWith("JAVASCRIPT_QUALIFIED_FIELD:"))
          scriptKinds.add("JAVASCRIPT_QUALIFIED_FIELD");
      }
    }

    assertThat(findTaskCount).isZero();
    assertThat(calculationTaskFound).isTrue();
    assertThat(scriptKinds).contains("JAVASCRIPT_VARIABLE", "JAVASCRIPT_QUALIFIED_FIELD");
    assertThat(OntologyT03T04T05Fixture.bodyForMaterial(input, findRef)).isEqualTo(findBody);
    assertThat(OntologyT03T04T05Fixture.bodyForMaterial(input, calculationRef))
        .contains("BigDecimal.ZERO", ".add(", ".multiply(");
    assertThat(OntologyT03T04T05Fixture.bodyForMaterial(input, scriptRef))
        .contains("config.amount", "form.amount", "amount = 0");
    assertThat(hasWholeBody(input, findRef)).isTrue();
  }

  @Test
  void diagnosticGrowthDoesNotIncreaseFinalRequestOrTruncateBodies() {
    String body = "void execute() { return; }\n";
    String diagnostic = "diagnostic-" + "x".repeat(300_000);
    ObjectNode smallEntry = diagnosticEntry(body, "small");
    ObjectNode largeEntry = diagnosticEntry(body, diagnostic);
    OntologyReadingPacket smallPacket = project("task-diagnostic", smallEntry);
    OntologyReadingPacket largePacket = project("task-diagnostic", largeEntry);
    OntologyRequestFactory factory = new OntologyRequestFactory();
    PreparedOntologyRequest small =
        factory.prepareUnbounded(
            smallPacket,
            FirstRoundInputs.none(),
            OntologyT03T04T05Fixture.profile(1_000_000, 100_000));
    PreparedOntologyRequest large =
        factory.prepareUnbounded(
            largePacket,
            FirstRoundInputs.none(),
            OntologyT03T04T05Fixture.profile(1_000_000, 100_000));

    ObjectNode smallVisible = visible(small);
    ObjectNode largeVisible = visible(large);
    assertThat(largeVisible).isEqualTo(smallVisible);
    assertThat(OntologyT03T04T05Fixture.CODEC.encodeCanonical(largeVisible).size())
        .isEqualTo(OntologyT03T04T05Fixture.CODEC.encodeCanonical(smallVisible).size());
    assertThat(
            new String(
                large.request().untrustedInputJson().copyToByteArray(), StandardCharsets.UTF_8))
        .doesNotContain(diagnostic);

    String materialRef = largePacket.input().path("materials").get(0).path("materialRef").asText();
    assertThat(OntologyT03T04T05Fixture.bodyForMaterial(largePacket.input(), materialRef))
        .isEqualTo(body);
    assertThat(largePacket.input().path("bodies")).hasSize(1);
    assertThat(
            largePacket
                .sourceMap()
                .path("originalEntries")
                .path("entry-diagnostic")
                .path("originalEvidence")
                .path("diagnostics")
                .get(0)
                .path("detail")
                .asText())
        .isEqualTo(diagnostic);
  }

  private static OntologyReadingPacket project(String taskRef, ObjectNode entry) {
    return new OntologyReadingProjector()
        .project(
            OntologyT03T04T05Fixture.corpus(entry),
            OntologyT03T04T05Fixture.singleton(taskRef, entry.path("entryId").asText()));
  }

  private static PreparedOntologyRequest prepare(OntologyReadingPacket packet) {
    return new OntologyRequestFactory()
        .prepare(
            packet, FirstRoundInputs.none(), OntologyT03T04T05Fixture.profile(2_000_000, 100_000));
  }

  private static ObjectNode visible(PreparedOntologyRequest prepared) {
    return OntologyT03T04T05Fixture.visibleRequestObject(prepared.request());
  }

  private static ObjectNode baseEntry(String entryId) {
    return OntologyT03T04T05Fixture.object()
        .put("entryId", entryId)
        .put("sourceKey", OntologyT03T04T05Fixture.SOURCE_KEY);
  }

  private static ObjectNode minimalJavaEntry(String entryId) {
    ObjectNode entry = baseEntry(entryId);
    addMethod(
        entry.putObject("java").putArray("methods"),
        "neutral.Workflow#execute",
        "execute",
        "void execute() { return; }\n");
    return entry;
  }

  private static ObjectNode diagnosticEntry(String body, String diagnostic) {
    ObjectNode entry = baseEntry("entry-diagnostic");
    entry
        .putObject("entry")
        .put("businessName", "Neutral Record")
        .put("pageBusinessPurpose", "preserve complete source");
    addMethod(
        entry.putObject("java").putArray("methods"), "neutral.Workflow#execute", "execute", body);
    entry.putArray("diagnostics").addObject().put("code", "PARSER_NOTE").put("detail", diagnostic);
    return entry;
  }

  private static ObjectNode callAndRangeEntry(String entryId, String body) {
    ObjectNode entry = baseEntry(entryId);
    ObjectNode method =
        addMethod(
            entry.putObject("java").putArray("methods"),
            "neutral.Workflow#execute",
            "execute",
            body);
    int savedStart = body.indexOf("amount = amount");
    method
        .putArray("controls")
        .addObject()
        .put("kind", "IF")
        .set("sourceRange", range(100 + savedStart, "amount = amount".length()));
    ArrayNode calls = entry.path("java").withArray("calls");
    addCall(calls, "call-read", "read-use");
    addCall(calls, "call-write", "write-use");
    return entry;
  }

  private static void addCall(ArrayNode calls, String callKey, String purpose) {
    ObjectNode call =
        calls
            .addObject()
            .put("callKey", callKey)
            .put("callerMethodKey", "neutral.Workflow#execute")
            .put("kind", "METHOD")
            .put("resolution", "CANDIDATES")
            .put("purpose", purpose)
            .put("context", "neutral-context")
            .put("actualArgumentsAST", "private-arguments-ast")
            .put("navigationDiagnostics", "private-navigation-diagnostic")
            .put("longSignature", "private-long-signature")
            .put("chainedReturnTree", "private-chained-return-tree");
    call.putArray("targets")
        .addObject()
        .put("methodKey", "neutral.Callback#run")
        .put("candidateState", "CANDIDATE")
        .put("signature", "private-target-signature");
  }

  private static ObjectNode addMethod(ArrayNode methods, String key, String name, String body) {
    ObjectNode method =
        methods
            .addObject()
            .put("methodKey", key)
            .put("kind", "METHOD")
            .put("declaringType", "neutral.Workflow")
            .put("name", name)
            .put("returnTypeText", "void")
            .put("bodyPresent", true);
    method.set(
        "source", source("src/main/java/neutral/Workflow.java", body, 1, body.length(), 100));
    return method;
  }

  private static ObjectNode source(String path, String text, int line, int length, int offset) {
    return OntologyT03T04T05Fixture.object()
        .put("path", path)
        .put("startLine", line)
        .put("endLine", line)
        .put("startOffsetUtf16", offset)
        .put("lengthUtf16", length)
        .put("text", text)
        .put("sourceSha256", OntologyT03T04T05Fixture.SOURCE_SHA);
  }

  private static ObjectNode range(int start, int length) {
    return OntologyT03T04T05Fixture.object()
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length);
  }

  private static String materialForBody(ObjectNode input, String body) {
    for (JsonNode material : input.path("materials")) {
      String materialRef = material.path("materialRef").asText();
      if (body.equals(OntologyT03T04T05Fixture.bodyForMaterial(input, materialRef)))
        return materialRef;
    }
    throw new AssertionError("missing material for body");
  }

  private static boolean hasWholeBody(ObjectNode input, String materialRef) {
    for (JsonNode location : input.path("sourceLocations")) {
      if (materialRef.equals(location.path("materialRef").asText())
          && "WHOLE_BODY".equals(location.path("navigationSupport").asText())) return true;
    }
    return false;
  }

  private static Set<String> refs(JsonNode nodes) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode node : nodes) result.add(node.path("locationRef").asText());
    return result;
  }

  private static void assertCatalogDefinition(JsonNode schema, Set<String> allowed) {
    if (allowed.isEmpty()) {
      assertThat(schema.toString()).doesNotContain("\"not\":{}");
      return;
    }
    List<String> matches = new java.util.ArrayList<>();
    JsonNode defs = schema.path("$defs");
    defs.fieldNames()
        .forEachRemaining(
            name -> {
              if (sameEnum(defs.path(name).path("enum"), allowed)) matches.add(name);
            });
    assertThat(matches).hasSize(1);
    String reference = "#/$defs/" + matches.get(0);
    assertThat(countRefs(schema, reference)).isGreaterThan(0);
  }

  private static boolean sameEnum(JsonNode node, Set<String> expected) {
    if (!node.isArray() || node.size() != expected.size()) return false;
    Set<String> actual = new LinkedHashSet<>();
    for (JsonNode value : node) actual.add(value.asText());
    return actual.equals(expected);
  }

  private static int countRefs(JsonNode node, String reference) {
    int count = reference.equals(node.path("$ref").asText()) ? 1 : 0;
    if (node.isObject()) {
      node.fields()
          .forEachRemaining(
              field -> {
                // Traversal is performed below through the mutable accumulator.
              });
      var fields = node.fields();
      while (fields.hasNext()) count += countRefs(fields.next().getValue(), reference);
    } else if (node.isArray()) {
      for (JsonNode value : node) count += countRefs(value, reference);
    }
    return count;
  }
}
