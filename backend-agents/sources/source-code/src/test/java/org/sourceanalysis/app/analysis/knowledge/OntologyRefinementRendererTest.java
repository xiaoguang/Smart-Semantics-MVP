package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Direct user-visible contracts for the refined ontology HTML renderer. */
class OntologyRefinementRendererTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String RESOURCE_ROOT = "/refinement-v1/";

  @Test
  void refinedHtmlKeepsPublicDetailsButNeverEmbedsPrivatePayloads() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode source = fixture("projection-baseline.json");
    addPrivatePayload(source);

    String html = new OntologyCatalogRenderer().htmlRefined(effectiveCatalog(source, input));

    assertThat(html).doesNotContain(
        "PRIVATE_RAW_NEVER_PUBLIC",
        "/Users/secret/private-source",
        "PRIVATE_CANDIDATE_TASK_METADATA");
    assertThat(html)
        .contains(
            "\\u003c/script\\u003e\\u003cscript\\u003ewindow.privatePayload=1\\u003c/script\\u003e")
        .doesNotContain("</script><script>window.privatePayload=1");
    assertThat(html)
        .doesNotContainPattern("(?is)<script\\b[^>]*\\bsrc\\s*=")
        .doesNotContainPattern("(?is)<link\\b[^>]*\\bhref\\s*=");

    ObjectNode product = firstObjectWith(source, "attributes");
    ObjectNode relation = firstRelationWith(source, "connectionFields");
    assertTextValuesEmbedded(html, product.path("attributes"));
    for (String field : List.of("connectionFields", "constraints", "conditions", "actions", "results")) {
      assertTextValuesEmbedded(html, relation.path(field));
    }
  }

  @Test
  void refinedHtmlRendersChineseInteractiveSvgGraphWithCompleteEmbeddedDetails() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode source = fixture("projection-baseline.json");
    OntologyRefinementInput.EffectiveCatalog catalog = effectiveCatalog(source, input);
    String html = new OntologyCatalogRenderer().htmlRefined(catalog);
    String embeddedData = embeddedData(html);

    ObjectNode relation = firstRelationWith(source, "connectionFields");
    JsonNode graphNode = catalog.toJson().path("objects").get(0);
    String nodeKey = graphNode.path("key").asText();
    String relationKey = relation.path("key").asText();

    assertThat(html).contains("<svg");
    assertThat(html).contains("data-node-key=\"" + nodeKey + "\"");
    assertThat(html).contains("data-relation-key=\"" + relationKey + "\"");
    assertThat(html).containsPattern("(?s)<(?:circle|rect|g)\\b[^>]*data-node-key=");
    assertThat(html).containsPattern("(?s)<(?:line|path|g)\\b[^>]*data-relation-key=");
    assertThat(html)
        .contains("全景", "本体", "关系", "属性", "指标", "维度", "规则", "连接字段", "约束", "条件", "动作", "结果");

    assertThat(embeddedData).contains("\"detailLines\"");
    assertTextValuesEmbedded(embeddedData, relation.path("connectionFields"));
    for (String field : List.of("constraints", "conditions", "actions", "results")) {
      assertTextValuesEmbedded(embeddedData, relation.path(field));
    }
    for (JsonNode detailLine : source.path("detailLines")) {
      assertTextValuesEmbedded(embeddedData, detailLine);
    }
  }

  @Test
  void refinedHtmlReadsBusinessScopesFromProjectionDataWithoutPrivateProjectionMetadata()
      throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode source = fixture("projection-baseline.json");
    ObjectNode projectionData = source.putObject("projectionData");
    ObjectNode scope = projectionData.putArray("businessScopes").addObject();
    scope.put("key", "scope-renderer");
    scope.put("name", "订单范围");
    scope.putArray("objectRefs").add("doc-order-001");
    scope.putArray("recordKeys").add("rel-order-east-product");
    projectionData.put("privateOtherKey", "PRIVATE_SCOPE_METADATA");
    projectionData.putObject("sourcePaths").put("replay", "/private/scope/source");

    String html = new OntologyCatalogRenderer().htmlRefined(effectiveCatalog(source, input));
    String embedded = embeddedData(html);
    ObjectNode browserData = (ObjectNode) JSON.readTree(embedded);

    JsonNode scopes = browserData.path("scopes");
    assertThat(scopes.size()).isEqualTo(1);
    JsonNode savedScope = scopes.get(0);
    assertThat(savedScope.path("key").asText()).isEqualTo("scope-renderer");
    assertThat(savedScope.path("name").asText()).isEqualTo("订单范围");
    assertThat(savedScope.path("objectRefs").size()).isEqualTo(1);
    assertThat(savedScope.path("objectRefs").get(0).asText()).isEqualTo("doc-order-001");
    assertThat(savedScope.path("recordKeys").size()).isEqualTo(1);
    assertThat(savedScope.path("recordKeys").get(0).asText()).isEqualTo("rel-order-east-product");
    assertThat(browserData.has("projectionData")).isFalse();
    assertThat(embedded).doesNotContain("PRIVATE_SCOPE_METADATA", "/private/scope/source");
  }

  @Test
  void refinedHtmlPublishesEffectiveProvenanceAndStatesWithoutPrivateMetadata() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode source = fixture("projection-baseline.json");
    addPrivatePayload(source);
    source.putObject("metadata")
        .put("taskPayload", "PRIVATE_TASK_PAYLOAD")
        .put("configPayload", "PRIVATE_CONFIG_PAYLOAD")
        .put("privatePath", "/private/renderer/config.json");

    ObjectNode document = (ObjectNode) source.path("objects").get(0);
    document
        .put("candidateState", "CANDIDATE_UNREVIEWED")
        .put("adoptionState", "NOT_ADOPTED")
        .put("sourceReviewState", "NOT_SOURCE_REVIEWED")
        .put("formalState", "WITHHELD");
    ((ObjectNode) source.withArray("issues").get(0)).put("state", "WITHHELD");

    String moduleReceiptId = "module-receipt:" + "9".repeat(64);
    ObjectNode catalogWire = effectiveCatalog(source, input).toJson();
    catalogWire.set("baseCheckpoint", structuredBaseCheckpoint(moduleReceiptId));
    OntologyRefinementInput.EffectiveCatalog catalog =
        new OntologyRefinementInput.EffectiveCatalog(catalogWire);

    String html = new OntologyCatalogRenderer().htmlRefined(catalog);
    String embedded = embeddedData(html);
    ObjectNode browserData = (ObjectNode) JSON.readTree(embedded);
    JsonNode effective = catalog.toJson();
    String effectiveSchemaVersion = effective.path("schemaVersion").asText();
    String publicSourceKind = effective.at("/sourceBasis/kind").asText();
    String publicSnapshotId = effective.at("/sourceBasis/snapshotId").asText();
    String baseCatalogResultReference =
        effective.at("/baseCheckpoint/catalogCheckpoint/moduleReceiptId/value").asText();

    assertThat(browserData.path("schemaVersion").asText())
        .isEqualTo(OntologyRefinementInput.EffectiveCatalog.VERSION)
        .isEqualTo(effectiveSchemaVersion);
    assertThat(browserData.has("producer")).isFalse();
    assertThat(browserData.at("/sourceBasis/kind").asText())
        .isEqualTo(publicSourceKind);
    assertThat(browserData.at("/sourceBasis/snapshotId").asText())
        .isEqualTo(publicSnapshotId);
    assertThat(browserData.at("/baseResult/moduleReceiptId").asText())
        .isEqualTo(baseCatalogResultReference);

    assertThat(browserData.at("/documents/0/candidateState").asText())
        .isEqualTo("CANDIDATE_UNREVIEWED");
    assertThat(browserData.at("/documents/0/adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(browserData.at("/documents/0/sourceReviewState").asText())
        .isEqualTo("NOT_SOURCE_REVIEWED");
    assertThat(browserData.at("/documents/0/formalState").asText()).isEqualTo("WITHHELD");
    assertThat(browserData.at("/administration/issues/0/state").asText()).isEqualTo("WITHHELD");

    int visibleEnd = html.indexOf("<script id=\"refined-ontology-data\"");
    assertThat(visibleEnd).isGreaterThan(0);
    String visibleMarkup = html.substring(0, visibleEnd);
    assertThat(visibleMarkup)
        .contains(
            "本页面仅作为阅读投影，不新增业务事实",
            "有效目录版本：" + effectiveSchemaVersion,
            "来源依据：" + publicSourceKind + " · 快照：" + publicSnapshotId,
            "基础目录结果：" + baseCatalogResultReference);
    assertThat(html)
        .doesNotContain(
            "PRIVATE_TASK_PAYLOAD",
            "PRIVATE_CONFIG_PAYLOAD",
            "/private/renderer/config.json",
            "PRIVATE_RAW_NEVER_PUBLIC",
            "/Users/secret/private-source",
            "PRIVATE_CANDIDATE_TASK_METADATA",
            "taskPayload",
            "configPayload",
            "privatePath",
            "analysisStepArtifactRoot",
            "analysisStepReceiptId",
            "schemaBundleRef",
            "preparedSource",
            "legacyCapture",
            "baseCheckpoint",
            "catalogCheckpoint",
            "moduleArtifactRoot",
            "moduleReceiptSha256");
    assertThat(browserData.has("baseCheckpoint")).isFalse();
    assertThat(browserData.at("/sourceBasis/preparedSource").isMissingNode()).isTrue();
    assertThat(browserData.at("/sourceBasis/legacyCapture").isMissingNode()).isTrue();
  }

  @Test
  void backgroundRelationButtonResolvesTheSavedBackgroundRelationDetails() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode source = fixture("actual-run4-projection.json");
    ObjectNode background = fixture("actual-run4-background-boundary.json");
    source.withArray("objects").add(background.path("objects").get(0).deepCopy());
    source.withArray("links").add(background.path("links").get(0).deepCopy());
    ArrayNode relations = source.withArray("links");
    source.remove(List.of("fixtureKind", "layoutMapping", "sourceFiles", "links"));
    source.set("relations", relations);
    source.put("schemaVersion", OntologyRefinementInput.EffectiveCatalog.VERSION);

    String html = new OntologyCatalogRenderer().htmlRefined(effectiveCatalog(source, input));
    ObjectNode browserData = (ObjectNode) JSON.readTree(embeddedData(html));
    assertThat(browserData.at("/administration/background/relations").findValuesAsText("key"))
        .contains("l308");
    assertThat(html).contains("商品由公共出入库明细机制引用");

    String appScript = html.substring(html.indexOf("const showEdge"));
    assertThat(appScript)
        .containsPattern(
            "const relation = array\\(view\\.relations\\)\\.concat\\(backgroundRelations\\(\\)\\)\\.find");
  }

  @Test
  void refinedHtmlPreservesMetricFormulaExpressionAndOrderedOperandsWithoutPrivatePayload()
      throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode source = fixture("projection-baseline.json");
    ArrayNode metrics = source.putArray("metrics");

    ObjectNode metric = metrics.addObject();
    metric.put("key", "metric-renderer-formula").put("name", "履约差额指标");
    metric
        .putObject("privateMetadata")
        .put("candidateTask", "PRIVATE_FORMULA_METADATA")
        .put("sourcePath", "/private/formula/source");
    metric.put("raw", "PRIVATE_FORMULA_RAW").put("sourcePath", "/private/metric/source");
    ObjectNode formula = metric.putObject("formula");
    formula.put("expression", "baseline - fulfilled");
    ArrayNode operands = formula.putArray("operands");
    operands
        .addObject()
        .put("key", "baseline")
        .put("name", "基准量")
        .put("meaning", "计算起点");
    operands
        .addObject()
        .put("key", "fulfilled")
        .put("name", "已履约量")
        .put("meaning", "计算扣减项");

    ObjectNode hostileMetric = metrics.addObject();
    hostileMetric.put("key", "metric-renderer-hostile").put("name", "脚本表达式样例");
    hostileMetric
        .putObject("formula")
        .put("expression", "</script><script>window.formulaPayload=1</script>");
    source
        .putArray("rawArtifacts")
        .addObject()
        .put("payload", "PRIVATE_FORMULA_RAW_ARTIFACT")
        .put("sourcePath", "/private/formula/raw");

    String html = new OntologyCatalogRenderer().htmlRefined(effectiveCatalog(source, input));
    String embedded = embeddedData(html);
    ObjectNode browserData = (ObjectNode) JSON.readTree(embedded);
    JsonNode renderedMetric = browserData.path("metrics").get(0);
    JsonNode renderedHostileMetric = browserData.path("metrics").get(1);

    assertThat(renderedMetric.path("key").asText()).isEqualTo("metric-renderer-formula");
    assertThat(renderedMetric.path("formula").path("expression").isTextual()).isTrue();
    assertThat(renderedMetric.path("formula").path("expression").asText())
        .isEqualTo("baseline - fulfilled");
    assertThat(renderedMetric.path("formula").path("operands").findValuesAsText("key"))
        .containsExactly("baseline", "fulfilled");
    assertThat(renderedMetric.path("formula").path("operands").findValuesAsText("name"))
        .containsExactly("基准量", "已履约量");
    assertThat(renderedHostileMetric.path("formula").path("expression").isTextual()).isTrue();
    assertThat(renderedHostileMetric.path("formula").path("expression").asText())
        .isEqualTo("</script><script>window.formulaPayload=1</script>");
    assertThat(html)
        .contains(
            "\\u003c/script\\u003e\\u003cscript\\u003ewindow.formulaPayload=1\\u003c/script\\u003e")
        .doesNotContain("</script><script>window.formulaPayload=1");
    assertThat(html)
        .doesNotContain(
            "PRIVATE_FORMULA_METADATA",
            "PRIVATE_FORMULA_RAW",
            "PRIVATE_FORMULA_RAW_ARTIFACT",
            "/private/formula/source",
            "/private/metric/source",
            "/private/formula/raw");
  }

  @Test
  void refinedHtmlPreservesConnectionFieldIdentifiersAndDirectionPresentation() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode source = fixture("projection-baseline.json");
    ObjectNode relation = firstRelationWith(source, "connectionFields");
    relation
        .put("referenceDirection", "upstreamCode references downstreamCode")
        .put("businessDirection", "上游记录向下游记录提供连接");
    relation.putObject("privateMetadata").put("sourcePath", "/private/relation/source");
    ArrayNode fieldRecords = JSON.createArrayNode();
    fieldRecords
        .addObject()
        .put("key", "upstreamCode")
        .put("name", "上游编码")
        .put("meaning", "上游记录编码")
        .put("id", "PRIVATE_FIELD_ID")
        .put("recordKey", "PRIVATE_FIELD_RECORD_KEY");
    fieldRecords
        .addObject()
        .put("key", "downstreamCode")
        .put("name", "下游编码")
        .put("meaning", "下游记录编码");
    relation.set("fields", fieldRecords.deepCopy());
    relation.set("connectionFields", fieldRecords.deepCopy());

    String html = new OntologyCatalogRenderer().htmlRefined(effectiveCatalog(source, input));
    String embedded = embeddedData(html);
    ObjectNode browserData = (ObjectNode) JSON.readTree(embedded);
    JsonNode renderedRelation = browserData.path("relations").get(0);

    assertThat(renderedRelation.path("connectionFields").findValuesAsText("key"))
        .containsExactly("upstreamCode", "downstreamCode");
    assertThat(renderedRelation.path("connectionFields").findValuesAsText("name"))
        .containsExactly("上游编码", "下游编码");
    assertThat(renderedRelation.path("connectionFields").findValuesAsText("meaning"))
        .containsExactly("上游记录编码", "下游记录编码");
    assertThat(renderedRelation.path("fields").findValuesAsText("key"))
        .containsExactly("upstreamCode", "downstreamCode");
    assertThat(renderedRelation.path("referenceDirection").asText())
        .isEqualTo("upstreamCode references downstreamCode");
    assertThat(renderedRelation.path("businessDirection").asText())
        .isEqualTo("上游记录向下游记录提供连接");
    assertThat(embedded)
        .doesNotContain("PRIVATE_FIELD_RECORD_KEY", "privateMetadata", "recordKey");

    // This Java test does not execute browser event handlers; CUA must validate actual detail
    // visibility. Keep only the emitted, context-specific presentation seam and its fallback.
    assertThat(html)
        .contains("关系记录方向", "字段标识")
        .containsPattern(
            "(?s)(?:connectionFields|fieldConnections|fields).{0,800}(?:字段标识|fieldIdentifier)"
                + "|(?:字段标识|fieldIdentifier).{0,800}(?:connectionFields|fieldConnections|fields)")
        .doesNotContain("verified FK", "已验证外键");
  }

  private static void addPrivatePayload(ObjectNode source) {
    firstObjectWith(source, "attributes")
        .put("meaning", "</script><script>window.privatePayload=1</script>");

    ObjectNode sourceFacets = firstObjectWith(source, "attributes").putObject("sourceFacets");
    sourceFacets
        .put("privateRawFacet", "PRIVATE_RAW_NEVER_PUBLIC")
        .put("privatePath", "/Users/secret/private-source")
        .put("candidateTaskMetadata", "PRIVATE_CANDIDATE_TASK_METADATA");

    ObjectNode rawArtifact = source.putArray("rawArtifacts").addObject();
    rawArtifact
        .put("payload", "PRIVATE_RAW_NEVER_PUBLIC")
        .put("privatePath", "/Users/secret/private-source")
        .putObject("metadata")
        .put("privateCandidateTaskMetadata", "PRIVATE_CANDIDATE_TASK_METADATA");
  }

  private static OntologyRefinementInput.EffectiveCatalog effectiveCatalog(
      ObjectNode source, OntologyRefinementInput input) {
    ObjectNode value = source.deepCopy();
    value.set("sourceBasis", input.sourceBasis());
    value.set("scope", input.toJson().path("scope").deepCopy());
    for (String field :
        List.of("objects", "detailLines", "relations", "issues", "isolated", "quarantined", "rawArtifacts")) {
      if (!value.has(field)) value.putArray(field);
    }
    return new OntologyRefinementInput.EffectiveCatalog(value);
  }

  private static ObjectNode structuredBaseCheckpoint(String moduleReceiptId) {
    ModulePublicationReference catalogCheckpoint =
        new ModulePublicationReference(
            new AnalysisStepModuleAddress(
                new AnalysisRunId("analysis-run:" + "a".repeat(64)),
                AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                6,
                "ontology-catalog-publisher"),
            new ModuleArtifactRoot("module-root:" + "b".repeat(64)),
            new ModuleReceiptId(moduleReceiptId),
            new Sha256Digest("c".repeat(64)));
    ObjectNode baseCheckpoint = JSON.createObjectNode();
    baseCheckpoint.putObject("checkpoint").put("fixtureKind", "STRUCTURED_BASE_CHECKPOINT");
    baseCheckpoint
        .putObject("evidencePublication")
        .put("fixtureKind", "STRUCTURED_EVIDENCE_PUBLICATION");
    baseCheckpoint.putObject("controls").put("fixtureKind", "STRUCTURED_CONTROLS");
    baseCheckpoint.putObject("selection").put("fixtureKind", "STRUCTURED_SELECTION");
    baseCheckpoint.set(
        "catalogCheckpoint", OntologyPublicationSupport.metadataNode(catalogCheckpoint));
    return baseCheckpoint;
  }

  private static OntologyRefinementInput canonicalInput() throws IOException {
    ObjectNode first = fixture("canonical-base.json");
    ObjectNode sourceMap = JsonNodeFactory.instance.objectNode();
    sourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    sourceMap.putArray("recordKeys")
        .add("ontology-use-local-canonical-l")
        .add("ontology-use-reference-joint-multi-subject");
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(
            "scope-renderer",
            List.of(
                "ontology-use-local-canonical-l",
                "ontology-use-reference-joint-multi-subject"));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("renderer", 2, 2, 0);
    return OntologyRefinementInput.readCanonicalWire(
        first, List.of(fixture("joint-multi-subject.json")), sourceMap, scope, budget);
  }

  private static ObjectNode firstObjectWith(ObjectNode source, String field) {
    for (JsonNode value : source.path("objects")) {
      if (value.isObject() && value.has(field)) return (ObjectNode) value;
    }
    throw new AssertionError("fixture has no object with field: " + field);
  }

  private static ObjectNode firstRelationWith(ObjectNode source, String field) {
    for (JsonNode value : source.path("relations")) {
      if (value.isObject() && value.has(field)) return (ObjectNode) value;
    }
    throw new AssertionError("fixture has no relation with field: " + field);
  }

  private static void assertTextValuesEmbedded(String html, JsonNode value) {
    if (value == null || value.isMissingNode() || value.isNull()) return;
    if (value.isTextual()) {
      if (!value.textValue().isBlank()) assertThat(html).contains(value.textValue());
      return;
    }
    if (value.isContainerNode()) {
      value.elements().forEachRemaining(child -> assertTextValuesEmbedded(html, child));
    }
  }

  private static String embeddedData(String html) {
    String opening = "<script id=\"refined-ontology-data\" type=\"application/json\">";
    int start = html.indexOf(opening);
    assertThat(start).as("renderer must embed a browser dataset").isGreaterThanOrEqualTo(0);
    int contentStart = start + opening.length();
    int end = html.indexOf("</script>", contentStart);
    assertThat(end).as("embedded browser dataset must close").isGreaterThan(contentStart);
    return html.substring(contentStart, end);
  }

  private static ObjectNode fixture(String name) throws IOException {
    try (InputStream stream =
        OntologyRefinementRendererTest.class.getResourceAsStream(RESOURCE_ROOT + name)) {
      if (stream == null) throw new IOException("missing fixture: " + name);
      return (ObjectNode) JSON.readTree(stream);
    }
  }
}
