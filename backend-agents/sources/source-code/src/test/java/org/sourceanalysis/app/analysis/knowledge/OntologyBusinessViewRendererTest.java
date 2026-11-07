package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Public HTML contract for the finite derived business view. */
class OntologyBusinessViewRendererTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final Pattern EMBEDDED_JSON =
      Pattern.compile("(?is)<script\\b[^>]*type=[\"']application/json[\"'][^>]*>(.*?)</script>");
  private static final Pattern PANEL_TABS = Pattern.compile("data-panel=[\"']([^\"']+)[\"']");

  @Test void semanticReadinessIsSharedByAllViewConsumers() throws Exception {
    ObjectNode source=derivedView();JsonNode original=source.path("effectiveCatalog").deepCopy();
    ObjectNode report=source.putObject("semanticCorrespondenceResolution").put("schemaVersion","ontology-semantic-correspondence-resolution-v7");
    for(String field:List.of("representations","parentComparisons","relationComparisons","propertyGroups","recordCorrespondences","sharedParentChecks","adoptionReceipts","displayGroups","scopeAssessments","useScopeDecisions","operationPairDecisions","quantityPresentations","relationRoleGroups","typeScopeAssessments","quantityComparability","effectConditions"))report.putArray(field);
    report.withArray("typeScopeAssessments").addObject().put("recordRef","business-hub").put("comparisonSubject","ENTITY_TYPE").put("decision","UNRESOLVED").put("globalTypeIdentityApplied",false);
    report.withArray("quantityComparability").addObject().put("recordRef","neutral-quantity").put("state","MEASUREMENT_BASIS_MISSING").put("automaticComparabilityEnabled",false);
    report.withArray("effectConditions").addObject().put("recordRef","relation-hub-loop-a").put("operation","QUERY_READ").put("state","REVIEWED_FACET_AVAILABLE").put("persistenceProven",false).put("actionApplicability","NOT_APPLICABLE");
    ObjectNode publicView=OntologyCatalogPublisher.publicResolvedSemanticBusinessView(source);
    assertThat(publicView.path("semanticCorrespondenceResolution")).isEqualTo(report);
    String html=new OntologyCatalogRenderer().htmlBusinessView(source),markdown=new OntologyCatalogRenderer().markdownBusinessView(source);
    assertThat(embeddedData(html).path("semanticCorrespondenceResolution")).isEqualTo(report);
    assertThat(html).contains("businessReadinessDetails","本量口径与可比边界","条件按操作区分");
    assertThat(markdown).contains("跨来源对应与适用范围","本量口径与可比边界","条件按操作区分","MEASUREMENT_BASIS_MISSING");
    assertThat(source.path("effectiveCatalog")).isEqualTo(original);
  }

  @Test void structuredReadingRetainsHtmlBusinessValuesAndGraph() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode record = ((ObjectNode) source.path("effectiveCatalog")).withArray("records").addObject()
        .put("id", "reading-quantity").put("kind", "measures").put("name", "amount")
        .put("formula", "original formula");
    ObjectNode resolution = source.putObject("semanticCorrespondenceResolution")
        .put("schemaVersion", "ontology-semantic-correspondence-resolution-v5");
    for (String field : List.of("representations", "parentComparisons", "relationComparisons", "propertyGroups", "recordCorrespondences", "sharedParentChecks", "adoptionReceipts", "displayGroups", "scopeAssessments", "useScopeDecisions", "operationPairDecisions", "relationRoleGroups")) resolution.putArray(field);
    resolution.putArray("quantityPresentations").addObject().put("recordRef", "reading-quantity")
        .put("expectedRecordSha256", OntologyRefinementImport.sha256(new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(record).copyToByteArray()))
        .putObject("fieldOverrides").put("formula", "sum(x.value)");
    source.putObject("businessReadinessAssessment")
        .put("schemaVersion", "ontology-business-readiness-assessment-v1")
        .putArray("effectConditions").addObject().put("recordRef", "relation-hub-loop-a").put("state", "UNASSESSED");
    source = OntologyCatalogPublisher.publicBusinessView(source);
    JsonNode original = source.deepCopy();
    OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
    Class<?> projection = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadingProjection");
    Method method = projection.getMethod("project", ObjectNode.class);
    JsonNode reading = (JsonNode) method.invoke(null, source);
    JsonNode html = embeddedData(renderer.htmlBusinessView(source));
    JsonNode shown = null;
    JsonNode htmlShown = null;
    for (JsonNode row : reading.at("/effectiveCatalog/records"))
      if ("reading-quantity".equals(row.path("id").asText())) shown = row;
    for (JsonNode row : html.at("/effectiveCatalog/records"))
      if ("reading-quantity".equals(row.path("id").asText())) htmlShown = row;
    assertThat(shown).isNotNull();
    assertThat(shown.path("formula")).isEqualTo(htmlShown.path("formula"));
    assertThat(shown.path("formula").asText()).isEqualTo("sum(x.value)");
    assertThat(reading.at("/semanticCorrespondenceResolution/quantityPresentations/0/fieldOverrides/formula").asText()).isEqualTo("sum(x.value)");
    assertThat(reading.path("businessReadinessAssessment")).isEqualTo(source.path("businessReadinessAssessment"));
    assertThat(reading.at("/effectiveCatalog/records/0")).isSameAs(source.at("/effectiveCatalog/records/0"));
    assertThat(shown).isNotSameAs(source.at("/effectiveCatalog/records/1"));
    assertThat(reading.at("/effectiveCatalog/overviewGraph")).isEqualTo(source.at("/effectiveCatalog/overviewGraph"));
    assertThat(reading.at("/effectiveCatalog/relations/0/from")).isEqualTo(html.at("/relations/0/from"));
    assertThat(reading.at("/effectiveCatalog/relations/0/to")).isEqualTo(html.at("/relations/0/to"));
    assertThat(reading.at("/effectiveCatalog/relations/0/conditions")).isEqualTo(html.at("/relations/0/conditions"));
    assertThat(reading.at("/effectiveCatalog/overviewGraph/edges/0/relationKey"))
        .isEqualTo(html.at("/graph/edges/0/relationKey"));
    assertThat(renderer.markdownBusinessView(source)).contains("sum(x.value)");
    assertThat(source).isEqualTo(original);
  }

  @Test void readinessHtmlEscapesSavedTextAndKeepsGraphDataset() throws Exception {
    ObjectNode source = OntologyCatalogPublisher.publicBusinessView(derivedView());
    ObjectNode report = source.putObject("semanticCorrespondenceResolution")
        .put("schemaVersion", "ontology-semantic-correspondence-resolution-v7");
    report.putArray("typeScopeAssessments"); report.putArray("quantityComparability"); report.putArray("effectConditions");
    ObjectNode assessment = source.putObject("businessReadinessAssessment")
        .put("schemaVersion", "ontology-business-readiness-assessment-v1")
        .put("sourceSemanticReportVersion", "ontology-semantic-correspondence-resolution-v7");
    assessment.putArray("typeScopeAssessments"); assessment.putArray("quantityComparability");
    assessment.putArray("effectConditions").addObject().put("recordRef", "<script>alert(1)</script>")
        .put("reviewState", "REVIEW_REQUIRED").put("persistenceAssessment", "NOT_EVALUATED")
        .put("sourceAvailability", "PERSISTED_RESULT_AVAILABLE").put("sourceReadState", "NOT_SELECTED")
        .put("adoptionState", "NOT_ADOPTED");
    String original = new OntologyCatalogRenderer().htmlBusinessView(source);
    Class<?> renderer = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadinessPresentation");
    Method render = renderer.getMethod("append", String.class, ObjectNode.class);
    String result = (String) render.invoke(null, original, source);
    assertThat(embeddedData(result)).isEqualTo(embeddedData(original));
    assertThat(result).contains("业务就绪评估", "待审阅", "未评估", "已保存结果可用", "未读取源码", "未采纳", "&lt;script&gt;alert(1)&lt;/script&gt;");
    assertThat(result).doesNotContain("<script>alert(1)</script>");
    assertThat(result).contains("ontology-business-readiness-assessment-v1", "ontology-semantic-correspondence-resolution-v7");
    Method withMetrics = renderer.getMethod("append", String.class, ObjectNode.class, java.util.Map.class,
        java.util.Map.class, String.class, String.class);
    String measured = (String) withMetrics.invoke(null, original, source,
        java.util.Map.of("handoff", 1, "currentView", 1, "denied", 0),
        java.util.Map.of("sourceRawTreesMaterialized", 0L, "metadataBytes", 123L),
        "NOT_SELECTED", "PERSISTED_VERIFIED");
    assertThat(measured).contains("data-handoff-reads=\"1\"", "data-current-view-reads=\"1\"",
        "data-source-raw-trees-materialized=\"0\"", "data-metadata-bytes=\"123\"");
    assertThat(embeddedData(measured)).isEqualTo(embeddedData(original));

    assertThat(org.junit.jupiter.api.Assertions.assertThrows(java.lang.reflect.InvocationTargetException.class,
        () -> render.invoke(null, "<html></html>", source)).getCause()).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void readinessVersionRequiresAllThreeAssessmentArrays() {
    ObjectNode source=derivedView();ObjectNode report=source.putObject("semanticCorrespondenceResolution").put("schemaVersion","ontology-semantic-correspondence-resolution-v7");
    for(String field:List.of("representations","parentComparisons","relationComparisons","propertyGroups","recordCorrespondences","sharedParentChecks","adoptionReceipts","displayGroups","scopeAssessments","useScopeDecisions","operationPairDecisions","quantityPresentations","relationRoleGroups"))report.putArray(field);
    org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,()->OntologyCatalogPublisher.publicResolvedSemanticBusinessView(source));
  }

  @Test void quantityPresentationIsSharedByHtmlAndMarkdownWithoutChangingRawRecords() throws Exception {
    ObjectNode source=derivedView();ObjectNode record=((ObjectNode)source.path("effectiveCatalog")).withArray("records").addObject()
        .put("id","neutral-quantity").put("kind","measures").put("name","neutral amount").put("formula","shared calculation text").put("unit","shared unit context");
    JsonNode original=source.path("effectiveCatalog").deepCopy();
    ObjectNode report=source.putObject("semanticCorrespondenceResolution").put("schemaVersion","ontology-semantic-correspondence-resolution-v5");
    for(String field:List.of("representations","parentComparisons","relationComparisons","propertyGroups","recordCorrespondences","sharedParentChecks","adoptionReceipts","displayGroups","scopeAssessments","useScopeDecisions","operationPairDecisions","relationRoleGroups"))report.putArray(field);
    ObjectNode q=report.putArray("quantityPresentations").addObject().put("recordRef","neutral-quantity")
        .put("expectedRecordSha256",OntologyRefinementImport.sha256(new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(record).copyToByteArray()));
    q.putObject("fieldOverrides").put("formula","sum(x.value)").put("unit","currency not declared");
    q.putObject("sharedContext").put("unit","shared unit context");
    String html=new OntologyCatalogRenderer().htmlBusinessView(source);JsonNode shown=null;
    for(JsonNode row:embeddedData(html).at("/effectiveCatalog/records"))if("neutral-quantity".equals(row.path("id").asText()))shown=row;
    assertThat(shown).isNotNull();assertThat(shown.path("formula").asText()).isEqualTo("sum(x.value)");
    assertThat(shown.path("unit").asText()).isEqualTo("currency not declared");
    assertThat(html).contains("本量单位");
    assertThat(new OntologyCatalogRenderer().markdownBusinessView(source)).contains("sum(x.value)","currency not declared");
    assertThat(source.path("effectiveCatalog")).isEqualTo(original);
  }

  @Test void roleGroupDetailsRetainFieldAndSeparateOriginalOperationFacets() throws Exception {
    ObjectNode source=derivedView();ObjectNode report=source.putObject("semanticCorrespondenceResolution").put("schemaVersion","ontology-semantic-correspondence-resolution-v5");
    for(String field:List.of("representations","parentComparisons","relationComparisons","propertyGroups","recordCorrespondences","sharedParentChecks","adoptionReceipts","displayGroups","scopeAssessments","useScopeDecisions","operationPairDecisions","quantityPresentations"))report.putArray(field);
    ObjectNode role=report.putArray("relationRoleGroups").addObject().put("groupKind","ROLE").put("primaryRef","relation-hub-loop-a").put("primaryEdgeKey","edge-x").put("groupId","role-x").put("graphRef","/effectiveCatalog/overviewGraph");
    role.putObject("referenceMechanism").put("holderTable","items").put("holderField","resource_id").put("targetTable","resources").put("targetField","id");
    role.putArray("members").addObject().put("recordRef","relation-hub-loop-a").putObject("operationFacet").putArray("conditions").add("keep source operation guard");
    String html=new OntologyCatalogRenderer().htmlBusinessView(source);
    assertThat(html).contains("本角色的字段连接","原操作说明（条件分别保留）","两角色的共同约束");
    assertThat(embeddedData(html).at("/semanticCorrespondenceResolution/relationRoleGroups/0/referenceMechanism/holderField").asText()).isEqualTo("resource_id");
  }

  @Test
  void scopedAdoptionShowsSeparateSaveAndQueryRatherThanTheHistoricalUnresolvedLabel() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode report = source.putObject("semanticCorrespondenceResolution").put("schemaVersion","ontology-semantic-correspondence-resolution-v5");
    report.putArray("useScopeDecisions").addObject().put("scopeKey","scope-x").put("decision","APPLY_VIEW");
    report.putArray("operationPairDecisions");report.putArray("scopeAssessments");
    ObjectNode group = report.putArray("displayGroups").addObject().put("primaryRef","relation-hub-loop-a")
        .put("subject","SCOPED_READ_WRITE_COMPLEMENT").put("applied",true).put("scopeKey","scope-x");
    group.putArray("memberRefs").add("relation-hub-loop-a").add("relation-hub-loop-b");
    ObjectNode read = group.putArray("operationObservations").addObject().put("operation","QUERY");
    read.putArray("filters").addObject().put("expression","read-only predicate");
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    assertThat(html).contains("保存侧", "查询侧", "限定适用已生效");
    assertThat(embeddedData(html).at("/semanticCorrespondenceResolution/displayGroups/0/operationObservations/0/filters/0/expression").asText())
        .isEqualTo("read-only predicate");
  }

  @Test
  void originalModelAndReviewedFacetSourcesAreDisplayedSeparately() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode report = source.putObject("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v4");
    report.putArray("recordCorrespondences"); report.putArray("scopeAssessments");
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    assertThat(html).contains("原模型引文", "已有源码审阅", "查询类型范围");
    assertThat(embeddedData(html).at("/semanticCorrespondenceResolution/schemaVersion").asText()).endsWith("-v4");
  }

  @Test
  void protectedDisplayGroupsKeepOriginalRecordsAndOperationScopedConditions() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode report = source.putObject("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v2");
    for (String field : List.of("representations", "parentComparisons", "relationComparisons", "propertyGroups", "recordCorrespondences", "sharedParentChecks", "adoptionReceipts")) report.putArray(field);
    ObjectNode group = report.putArray("displayGroups").addObject().put("id", "protected-group")
        .put("primaryRef", "relation-hub-loop-a").put("applied", true).put("conditionsEquivalentClaim", false);
    group.putArray("memberRefs").add("relation-hub-loop-a").add("relation-hub-loop-b");
    group.putArray("operationObservations").addObject().put("recordRef", "relation-hub-loop-b")
        .putArray("conditions").addObject().put("kind", "QUERY_FILTER").put("when", "old query guard");
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    assertThat(embeddedData(html).path("relations")).hasSize(2);
    assertThat(embeddedData(html).at("/semanticCorrespondenceResolution/displayGroups/0/conditionsEquivalentClaim").asBoolean()).isFalse();
    assertThat(html).contains("受保护的关系显示归组", "relationAliases", "old query guard", "旧记录的操作范围及条件");
  }

  @Test
  void exposesQualifiedRepresentationAndComparisonReceiptsWithoutChangingBusinessRecords()
      throws Exception {
    ObjectNode source = derivedView();
    ObjectNode resolution = source.putObject("semanticCorrespondenceResolution");
    resolution.put("schemaVersion", "ontology-semantic-correspondence-resolution-v1");
    resolution.putArray("representations").addObject().put("memberRef", "candidate-view")
        .put("representativeRef", "type-hub").put("applied", true);
    resolution.putArray("relationComparisons").addObject().put("recordRef", "relation-hub-loop-a")
        .put("decision", "UNRESOLVED").put("reviewState", "NEEDS_REVIEW").put("applied", false);
    resolution.putArray("propertyGroups");
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    JsonNode browser = embeddedData(html);
    assertThat(browser.at("/semanticCorrespondenceResolution/representations/0/representativeRef").asText())
        .isEqualTo("type-hub");
    assertThat(browser.at("/semanticCorrespondenceResolution/relationComparisons/0/decision").asText())
        .isEqualTo("UNRESOLVED");
    assertThat(directKeys(browser.path("relations"))).containsExactly("relation-hub-loop-a", "relation-hub-loop-b");
    assertThat(html).contains("同一、互补与差异", "原始观察与表示");
  }

  @Test
  void rendersDeclaredDerivedShapeAsCanonicalPanoramaAndClickableTypeLists() throws Exception {
    ObjectNode source = derivedView();

    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    JsonNode browser = embeddedData(html);

    assertThat(firstPanelTab(html)).isEqualTo("panorama");
    assertThat(html)
        .contains(
            "<section id=\"panorama\" class=\"panel active\">",
            "业务本体全景",
            "role=\"tablist\"",
            "data-cat=",
            "addEventListener('click'");
    assertThat(browser.path("schemaVersion").asText()).isEqualTo("ontology-derived-view-v1");
    assertThat(directKeys(browser.path("typeViews")))
        .containsExactly("type-hub", "type-transfer", "type-archive");
    assertThat(directKeys(browser.path("objects")))
        .containsExactly("type-hub", "type-transfer", "type-archive");
    assertThat(browser.path("objects").get(0).path("properties").findValuesAsText("key"))
        .containsExactly("property-hub-code");
    assertThat(browser.path("objects").get(0).path("detailLines").findValuesAsText("key"))
        .containsExactly("detail-hub-row");

    for (String category : List.of("actions", "rules", "measures", "metrics", "dimensions")) {
      assertThat(browser.path("normalizedRecords").path(category).size())
          .as("normalized %s records are available to the interactive category list", category)
          .isEqualTo(1);
      assertThat(html).contains("\"" + category + "\"");
    }
    assertThat(browser.at("/effectiveCatalog/records").findValuesAsText("key"))
        .doesNotContain("candidate-shadow-type");
    assertThat(html)
        .doesNotContain(
            "PRIVATE_RENDERER_RAW",
            "PRIVATE_REVIEW_STATE",
            "/Users/fixture/private-source",
            "candidate-shadow-type",
            "采购修正版",
            "395项",
            "请购",
            "仓库");
  }

  @Test
  void preservesRelationDetailsDistinctParallelSelfLoopIdsAndExplicitScopeSelection()
      throws Exception {
    String html = new OntologyCatalogRenderer().htmlBusinessView(derivedView());
    JsonNode browser = embeddedData(html);
    JsonNode relations = browser.path("relations");
    JsonNode edges = browser.at("/graph/edges");

    assertThat(directKeys(relations)).containsExactly("relation-hub-loop-a", "relation-hub-loop-b");
    assertThat(relations.at("/0/connections/0/holderField").asText()).isEqualTo("hubTransferRef");
    assertThat(relations.at("/0/connections/0/targetIdentityField").asText())
        .isEqualTo("hubIdentity");
    assertThat(relations.at("/0/conditions/0/text").asText()).isEqualTo("transfer is enabled");
    assertThat(relations.at("/0/actions/0/name").asText()).isEqualTo("record transfer");
    assertThat(relations.at("/0/results/0/name").asText()).isEqualTo("transfer reference saved");
    assertThat(edges.findValuesAsText("key")).containsExactly("edge-hub-loop-a", "edge-hub-loop-b");
    assertThat(edges.findValuesAsText("relationKey"))
        .containsExactly("relation-hub-loop-a", "relation-hub-loop-b");
    assertThat(edges.findValuesAsText("from")).containsExactly("type-hub", "type-hub");
    assertThat(edges.findValuesAsText("to")).containsExactly("type-hub", "type-hub");
    assertThat(stringValues(browser.at("/scopes/0/relationRefs")))
        .containsExactly("relation-hub-loop-a");

    String script = pageScript(html);
    assertThat(script)
        .contains("relationRefs")
        .doesNotContain("scopeKeys.has(edge.from) && scopeKeys.has(edge.to)");
    assertThat(html)
        .contains(
            "hubTransferRef",
            "hubIdentity",
            "transfer is enabled",
            "record transfer",
            "transfer reference saved",
            "data-relation-key=\"relation-hub-loop-a\"",
            "data-relation-key=\"relation-hub-loop-b\"");
  }

  @Test
  void retainsOrderedGraphEdgePathOccurrencesInTheEmbeddedDataset() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode effective = (ObjectNode) source.path("effectiveCatalog");
    ObjectNode edge = (ObjectNode) effective.at("/overviewGraph/edges/0");
    edge.putArray("path").add("type-hub").add("type-transfer").add("type-hub").add("type-transfer");

    JsonNode browser = embeddedData(new OntologyCatalogRenderer().htmlBusinessView(source));

    assertThat(browser.at("/graph/edges/0/path"))
        .isEqualTo(
            JSON.valueToTree(List.of("type-hub", "type-transfer", "type-hub", "type-transfer")));
  }

  @Test
  void rendersMetricOnlyDerivedViewWithoutInventingAnEntity() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode effective = (ObjectNode) source.path("effectiveCatalog");
    effective.putArray("objects").removeAll();
    effective.putArray("relations").removeAll();
    effective.putArray("records").removeAll();
    ((ObjectNode) effective.path("overviewGraph")).putArray("nodes").removeAll();
    ((ObjectNode) effective.path("overviewGraph")).putArray("edges").removeAll();
    ObjectNode presentationData = (ObjectNode) source.path("presentationData");
    presentationData.putArray("typeViews").removeAll();
    ObjectNode normalized = (ObjectNode) presentationData.path("normalizedRecords");
    for (String category : List.of("actions", "rules", "measures", "dimensions")) {
      normalized.putArray(category).removeAll();
    }

    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    JsonNode browser = embeddedData(html);

    assertThat(browser.path("objects")).isEmpty();
    assertThat(browser.path("typeViews")).isEmpty();
    assertThat(browser.path("normalizedRecords").path("metrics").findValuesAsText("key"))
        .containsExactly("metric-capacity-delta");
    assertThat(html).contains("Metric-only summary", "metric-capacity-delta");
    assertThat(html).doesNotContain("type-hub", "type-transfer", "type-archive");
  }

  @Test
  void freshMetricKeepsItsQuestionAndSafeFormulaBindingsReadable() throws Exception {
    ObjectNode source = derivedView();
    String question = "Does the fixture total change?";
    ObjectNode metric =
        (ObjectNode)
            source.path("presentationData").path("normalizedRecords").path("metrics").get(0);
    metric.removeAll();
    metric
        .put("key", "metric-neutral-question")
        .put("id", "metric-neutral-question")
        .put("kind", "metrics")
        .put("businessQuestion", question)
        .put("name", question)
        .put("operator", "SUM")
        .put("explanation", "Neutral fixture calculation explanation.")
        .put("raw", "PRIVATE_METRIC_RAW")
        .put("path", "/Users/fixture/private-metric.json");
    ObjectNode formula = metric.putObject("formula");
    formula
        .put("expression", "sum(fixtureValue)")
        .put("operator", "SUM")
        .put("explanation", "Neutral fixture formula explanation.");
    metric.put("formulaLabel", "sum(fixtureValue)");
    ObjectNode operand = formula.putArray("operands").addObject();
    operand.put("key", "measure-fixture-input").put("name", "Neutral fixture input");
    ObjectNode binding = operand.putObject("binding");
    binding.put("kind", "MEASURE").put("expression", "fixture quantity field");
    binding
        .putObject("context")
        .put("scopeExpression", "Neutral fixture scope")
        .put("sourceRef", "private/fixture-source.java")
        .put("evidence", "PRIVATE_BINDING_EVIDENCE")
        .put("path", "/Users/fixture/private-binding.java");
    ((ObjectNode) source.path("effectiveCatalog"))
        .withArray("records")
        .add(metric.deepCopy());
    ObjectNode explanationOnlyMetric =
        ((ObjectNode) source.path("presentationData"))
            .with("normalizedRecords")
            .withArray("metrics")
            .addObject();
    explanationOnlyMetric
        .put("key", "metric-explanation-only")
        .put("id", "metric-explanation-only")
        .put("kind", "metrics")
        .put("businessQuestion", "What does the fixture explanation say?")
        .put("name", "What does the fixture explanation say?")
        .put("operator", "COUNT")
        .put("explanation", "Neutral explanation without a formula expression.");
    explanationOnlyMetric
        .putObject("formula")
        .put("operator", "COUNT")
        .put("explanation", "Neutral explanation without a formula expression.");
    ((ObjectNode) source.path("effectiveCatalog"))
        .withArray("records")
        .add(explanationOnlyMetric.deepCopy());

    String html = new OntologyCatalogRenderer().htmlFreshCandidateView(source);
    JsonNode browser = embeddedData(html);
    JsonNode renderedMetric = browser.at("/normalizedRecords/metrics/0");

    assertThat(renderedMetric.path("businessQuestion").asText()).isEqualTo(question);
    assertThat(renderedMetric.path("name").asText())
        .as("the stored question is the metric's user-facing label")
        .isEqualTo(question);
    assertThat(renderedMetric.path("operator").asText()).isEqualTo("SUM");
    assertThat(renderedMetric.path("explanation").asText())
        .isEqualTo("Neutral fixture calculation explanation.");
    assertThat(renderedMetric.at("/formula/expression").asText())
        .isEqualTo("sum(fixtureValue)");
    assertThat(renderedMetric.at("/formula/operator").asText()).isEqualTo("SUM");
    assertThat(renderedMetric.at("/formula/explanation").asText())
        .isEqualTo("Neutral fixture formula explanation.");
    assertThat(renderedMetric.at("/formula/operands/0/binding/kind").asText())
        .isEqualTo("MEASURE");
    assertThat(renderedMetric.at("/formula/operands/0/binding/expression").asText())
        .isEqualTo("fixture quantity field");
    assertThat(renderedMetric.at("/formula/operands/0/binding/context/scopeExpression").asText())
        .isEqualTo("Neutral fixture scope");
    assertThat(renderedMetric.path("formulaLabel").asText()).isEqualTo("sum(fixtureValue)");
    JsonNode safeBindingContext = renderedMetric.at("/formula/operands/0/binding/context");
    assertThat(safeBindingContext.has("sourceRef")).isFalse();
    assertThat(safeBindingContext.has("evidence")).isFalse();
    assertThat(safeBindingContext.has("path")).isFalse();
    JsonNode renderedExplanationOnlyMetric = browser.at("/normalizedRecords/metrics/1");
    assertThat(renderedExplanationOnlyMetric.path("operator").asText()).isEqualTo("COUNT");
    assertThat(renderedExplanationOnlyMetric.path("explanation").asText())
        .isEqualTo("Neutral explanation without a formula expression.");
    assertThat(renderedExplanationOnlyMetric.path("formulaLabel").isMissingNode()).isTrue();
    assertThat(renderedExplanationOnlyMetric.at("/formula/expression").isMissingNode()).isTrue();
    assertThat(browser.toString())
        .doesNotContain(
            "PRIVATE_METRIC_RAW",
            "PRIVATE_BINDING_EVIDENCE",
            "/Users/fixture/private-metric.json",
            "/Users/fixture/private-binding.java",
            "private/fixture-source.java");
    assertThat(html)
        .contains(question, "Neutral fixture calculation explanation.", "sum(fixtureValue)")
        .doesNotContain("PRIVATE_METRIC_RAW", "PRIVATE_BINDING_EVIDENCE");
    assertThat(pageScript(html))
        .as("fresh metric details keep a saved formula separate from operator and explanation")
        .contains("r.formulaLabel", "计算操作", "计算说明", "输入绑定");
  }

  @Test
  void freshScopeBrowserGraphContainsOnlyItsObjectsAndExplicitRelationEndpoints()
      throws Exception {
    ObjectNode source = derivedView();
    ObjectNode effective = (ObjectNode) source.path("effectiveCatalog");
    ObjectNode firstRelation = (ObjectNode) effective.path("relations").get(0);
    firstRelation.put("from", "type-hub").put("to", "type-transfer");
    ObjectNode parallelRelation = (ObjectNode) effective.path("relations").get(1);
    parallelRelation.put("from", "type-hub").put("to", "type-archive");
    ObjectNode firstEdge = (ObjectNode) effective.at("/overviewGraph/edges/0");
    firstEdge.put("from", "type-hub").put("to", "type-transfer");
    ObjectNode parallelEdge = (ObjectNode) effective.at("/overviewGraph/edges/1");
    parallelEdge.put("from", "type-hub").put("to", "type-archive");

    ObjectNode scope = (ObjectNode) effective.path("scopes").get(0);
    scope.putArray("objects").add("type-hub");
    ObjectNode scopeView = scope.putObject("view");
    ObjectNode scopeGraph = scopeView.putObject("graph");
    scopeGraph
        .putArray("nodes")
        .add(named("type-hub", "Workspace"))
        .add(named("type-transfer", "Transfer"));
    ObjectNode selectedEdge = graphEdge("edge-hub-loop-a", "relation-hub-loop-a");
    selectedEdge.put("from", "type-hub").put("to", "type-transfer");
    scopeGraph.putArray("edges").add(selectedEdge);

    JsonNode browser =
        embeddedData(new OntologyCatalogRenderer().htmlFreshCandidateView(source));
    JsonNode renderedScope = browser.path("scopes").get(0);

    assertThat(renderedScope.at("/view/graph/nodes").findValuesAsText("key"))
        .containsExactly("type-hub", "type-transfer");
    assertThat(renderedScope.at("/view/graph/edges").findValuesAsText("relationKey"))
        .containsExactly("relation-hub-loop-a");
    assertThat(renderedScope.at("/view/graph/edges/0/from").asText()).isEqualTo("type-hub");
    assertThat(renderedScope.at("/view/graph/edges/0/to").asText()).isEqualTo("type-transfer");
    assertThat(renderedScope.at("/view/graph/nodes").findValuesAsText("key"))
        .doesNotContain("type-archive");
    assertThat(renderedScope.at("/view/graph/edges").findValuesAsText("relationKey"))
        .doesNotContain("relation-hub-loop-b");
  }

  @Test
  void markdownRendersTheSameSafeDerivedClaimsAndProvenanceAsThePublicView() throws Exception {
    ObjectNode source = derivedView();
    source
        .putObject("sourceBasis")
        .put("kind", "FINITE_SOURCE_REVIEW")
        .put("snapshotId", "fixture-safe-source-v7");
    source
        .putArray("memberEvidence")
        .addObject()
        .put("authority", "FINITE_SOURCE_REVIEW")
        .put("sourceVersion", "fixture-safe-source-v7")
        .put("sourcePath", "/Users/fixture/private-source")
        .put("raw", "PRIVATE_RENDERER_RAW")
        .put("reviewReceipt", "PRIVATE_REVIEW_STATE");

    OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
    Method markdownMethod = null;
    try {
      markdownMethod = renderer.getClass().getMethod("markdownBusinessView", ObjectNode.class);
    } catch (NoSuchMethodException ignored) {
      // Keep this test compilable while establishing RED against the missing public seam.
    }
    assertThat(markdownMethod)
        .as("the published derived view has a public Markdown reader")
        .isNotNull();
    String markdown = (String) markdownMethod.invoke(renderer, source);

    assertThat(markdown)
        .contains(
            "type-hub",
            "relation-hub-loop-a",
            "relation-hub-loop-b",
            "hubTransferRef",
            "hubIdentity",
            "transfer is enabled",
            "record transfer",
            "transfer reference saved",
            "scope-hub",
            "relation-hub-loop-a",
            "FINITE_SOURCE_REVIEW",
            "fixture-safe-source-v7")
        .doesNotContain(
            "PRIVATE_RENDERER_RAW",
            "PRIVATE_REVIEW_STATE",
            "/Users/fixture/private-source",
            "candidate-shadow-type");
  }

  @Test
  void preservesReviewedStatementsAndTypedSourcesInHtmlAndMarkdownWithoutPrivateEvidence()
      throws Exception {
    ObjectNode source = derivedView();
    ArrayNode reviewed = ((ObjectNode) source.path("presentationData")).putArray("latestReviewed");
    ArrayNode expected = JSON.createArrayNode();
    List<String> statements = new java.util.ArrayList<>();

    for (int i = 1; i <= 23; i++) {
      String suffix = "%02d".formatted(i);
      String statementText = "Reviewed workspace statement " + suffix;
      statements.add(statementText);

      ObjectNode row = reviewed.addObject();
      ObjectNode safe = expected.addObject();
      for (ObjectNode target : List.of(row, safe)) {
        target.put("scopeKey", "scope-workspace-" + suffix);
        target.put("scopeLabel", "Workspace " + suffix);
        target.put("recordRef", "response:fixture:slot-" + suffix + ":links:relation-" + suffix);
        target.put("relationLabel", "Workspace relation " + suffix);
        target.put("layer", "RELATION");
        target.put("facet", "conditions");
        target.put("statement", statementText);
        target.put("operationScope", "PAGE_SELECTION");
        target.put("kind", "condition");
        target.put("authority", "REAL_MODEL_ANSWER");
        target.put("author", "fixture-reviewed-author");
      }
      ObjectNode ref = row.putArray("sourceRefs").addObject();
      ref.put("unitRef", "unit-fixture-" + suffix);
      ref.put("sourceRef", "source-fixture-" + suffix);
      ref.put("symbol", "workspaceRule" + suffix);
      ref.put("bodySha256", "%064x".formatted(i));
      ref.put("raw", "PRIVATE_SOURCE_RAW_" + suffix);
      ref.put("path", "/Users/fixture/private-source-" + suffix);
      ref.put("reviewReceipt", "PRIVATE_SOURCE_RECEIPT_" + suffix);
      ObjectNode safeRef = safe.putArray("sourceRefs").addObject();
      safeRef.put("unitRef", "unit-fixture-" + suffix);
      safeRef.put("sourceRef", "source-fixture-" + suffix);
      safeRef.put("symbol", "workspaceRule" + suffix);
      safeRef.put("bodySha256", "%064x".formatted(i));
      row.put("raw", "PRIVATE_REVIEW_RAW_" + suffix);
      row.put("path", "/Users/fixture/private-review-" + suffix);
      row.put("reviewReceipt", "PRIVATE_REVIEW_RECEIPT_" + suffix);
    }

    OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
    String html = renderer.htmlBusinessView(source);
    JsonNode browserRows = embeddedData(html).path("latestReviewed");
    assertThat(browserRows).isEqualTo(expected);
    assertThat(browserRows).hasSize(23);
    assertThat(browserRows.findValuesAsText("statement")).containsExactlyElementsOf(statements);
    assertThat(browserRows.get(0).path("sourceRefs").get(0).isObject()).isTrue();
    assertThat(browserRows.get(0).path("sourceRefs").get(0).path("unitRef").asText())
        .isEqualTo("unit-fixture-01");

    String markdown = renderer.markdownBusinessView(source);
    int previousStatement = -1;
    for (int i = 0; i < statements.size(); i++) {
      String statementText = statements.get(i);
      int position = markdown.indexOf(statementText);
      assertThat(position)
          .as("statement %s remains in source order", i + 1)
          .isGreaterThan(previousStatement);
      previousStatement = position;
      String suffix = "%02d".formatted(i + 1);
      assertThat(markdown)
          .contains(
              "unit-fixture-" + suffix,
              "source-fixture-" + suffix,
              "workspaceRule" + suffix,
              "%064x".formatted(i + 1));
    }
    assertThat(html + markdown)
        .doesNotContain(
            "PRIVATE_SOURCE_RAW_",
            "PRIVATE_REVIEW_RAW_",
            "PRIVATE_SOURCE_RECEIPT_",
            "PRIVATE_REVIEW_RECEIPT_",
            "/Users/fixture/private-source-",
            "/Users/fixture/private-review-");
  }

  @Test
  void rendersSixSemanticFacetsWithoutGuessingTheSeventhRelation() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode effective = (ObjectNode) source.path("effectiveCatalog");
    ArrayNode relations = effective.putArray("relations");
    ArrayNode edges = ((ObjectNode) effective.path("overviewGraph")).putArray("edges");
    List<String> facets = List.of("business-handoff", "field-reference", "person-role",
        "action-result", "condition", "observation", "unclassified");
    List<String> colors = List.of("#176c5b", "#7d9c9b", "#7261a8", "#b06632",
        "#a25763", "#b38a35", "#6b7b88");
    for (int i = 0; i < facets.size(); i++) {
      ObjectNode relation = relation("neutral-relation-" + i, "neutral-edge-" + i);
      relation.put("to", "type-transfer");
      ObjectNode edge = graphEdge("neutral-edge-" + i, "neutral-relation-" + i);
      edge.put("to", "type-transfer");
      if (i < 6) {
        relation.put("relationFacet", facets.get(i));
        edge.put("relationFacet", facets.get(i));
      }
      relations.add(relation); edges.add(edge);
    }
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    String serverSvg = html.substring(html.indexOf("<div id=\"graph\">"),
        html.indexOf("<p class=\"graph-help\">"));
    for (int i = 0; i < facets.size(); i++) {
      Matcher group = Pattern.compile("(?s)<g[^>]*data-relation-key=\"neutral-relation-" + i
          + "\"[^>]*>.*?</g>").matcher(serverSvg);
      assertThat(group.find()).as("the distinct relation is drawn, even with an identical name").isTrue();
      assertThat(group.group()).contains("data-relation-facet=\"" + facets.get(i) + "\"",
          "stroke=\"" + colors.get(i) + "\"",
          "url(#ontology-arrow-" + facets.get(i) + ")");
      if (i == 1 || i == 5) assertThat(group.group()).contains("stroke-dasharray=\"6 4\"");
    }
    assertThat(embeddedData(html).at("/relations/6/relationFacet").isMissingNode()).isTrue();
  }

  @Test
  void keepsBusinessFlowSeparateFromFlatAndNestedReferenceDirections() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode flat = (ObjectNode) source.at("/effectiveCatalog/relations/0");
    flat.put("relationFacet", "business-handoff").put("to", "type-transfer")
        .put("referenceFrom", "type-hub").put("referenceTo", "type-transfer")
        .put("flowFrom", "type-transfer").put("flowTo", "type-hub");
    ObjectNode first = (ObjectNode) source.at("/effectiveCatalog/overviewGraph/edges/0");
    first.put("relationFacet", "business-handoff").put("to", "type-transfer");
    first.putArray("path").add("type-hub").add("type-transfer").add("type-hub");
    ObjectNode nested = (ObjectNode) source.at("/effectiveCatalog/relations/1");
    nested.putObject("referenceDirection").put("fromRef", "type-hub").put("toRef", "type-archive");
    nested.putObject("businessDirection").put("fromRef", "type-archive").put("toRef", "type-hub");
    ObjectNode before = source.deepCopy();
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    JsonNode browser = embeddedData(html);
    JsonNode firstPresentation = browser.at("/relationPresentation/relation-hub-loop-a");
    assertThat(firstPresentation.at("/referenceDirection/fromRef").asText()).isEqualTo("type-hub");
    assertThat(firstPresentation.at("/businessDirection/fromRef").asText()).isEqualTo("type-transfer");
    assertThat(browser.at("/relationPresentation/relation-hub-loop-b/referenceDirection/toRef").asText())
        .isEqualTo("type-archive");
    assertThat(browser.at("/graph/edges/0/path"))
        .isEqualTo(JSON.valueToTree(List.of("type-hub", "type-transfer", "type-hub")));
    String server = html.substring(0, html.indexOf("<script id=\"business-view-data\""));
    assertThat(server).contains("data-from=\"type-transfer\" data-to=\"type-hub\"");
    assertThat(source).isEqualTo(before);
  }

  @Test
  void doesNotInventAFieldReferenceDirectionFromBareRelationEndpoints() throws Exception {
    ObjectNode source = derivedView();
    JsonNode browser = embeddedData(new OntologyCatalogRenderer().htmlBusinessView(source));
    assertThat(browser.at("/relationPresentation/relation-hub-loop-a/referenceDirection").isMissingNode())
        .isTrue();
    assertThat(browser.at("/relations/0/from").asText()).isEqualTo("type-hub");
  }

  @Test
  void separatesAppliedEndpointsFromDeferredOwnershipAndOriginalCandidateState() throws Exception {
    ObjectNode dataset = JSON.createObjectNode();
    ObjectNode derived = JSON.createObjectNode();
    derived.putObject("effectiveCatalog").putArray("relations").addObject()
        .put("key", "current-neutral").put("from", "type-hub").put("to", "type-transfer")
        .put("adoptionState", "NOT_ADOPTED");
    derived.putArray("memberEvidence").addObject().put("authority", "CURRENT_HANDOFF_RECORD")
        .put("id", "current-neutral").putObject("originalRecord").put("key", "saved-neutral");
    ObjectNode plan = JSON.createObjectNode(); ArrayNode decisions = plan.putArray("decisions");
    ArrayNode receipts = derived.putArray("dispositions");
    String[] facets = {"ENDPOINT_DEFINITION", "CONTENT_PARENT", "RELATION_IDENTITY"};
    String[] slots = {"TO", "FROM", "RELATION"};
    for (int i = 0; i < facets.length; i++) {
      decisions.addObject().put("decisionId", "arbitrary-id-" + i).put("targetRecordRef", "saved-neutral")
          .put("facet", facets[i]).put("slot", slots[i]).put("disposition", i == 0 ? "APPLY" : "DEFER")
          .put("targetDefinitionRef", "priorView/type-transfer");
      receipts.addObject().put("kind", "ADOPTION_DECISION").put("authority", "VIEW_ADOPTION")
          .put("decisionId", "arbitrary-id-" + i).put("target", "saved-neutral")
          .put("status", i == 0 ? "APPLY" : "DEFER");
    }
    ObjectNode before = derived.deepCopy();
    Method projection = OntologyCatalogRenderer.class.getDeclaredMethod("appendViewAdoptionStatus",
        ObjectNode.class, ObjectNode.class, ObjectNode.class);
    projection.setAccessible(true); projection.invoke(null, dataset, derived, plan);
    JsonNode summaries = dataset.at("/viewAdoptionByRecord/current-neutral");
    assertThat(summaries.size()).isEqualTo(3);
    assertThat(summaries.get(0).path("facet").asText()).isEqualTo("ENDPOINT_DEFINITION");
    assertThat(summaries.get(0).path("status").asText()).isEqualTo("APPLY");
    assertThat(summaries.get(1).path("status").asText()).isEqualTo("DEFER");
    assertThat(summaries.get(2).path("status").asText()).isEqualTo("DEFER");
    assertThat(derived).isEqualTo(before);
    receipts.add(receipts.get(0).deepCopy());
    ObjectNode ambiguous = JSON.createObjectNode();
    projection.invoke(null, ambiguous, derived, plan);
    assertThat(ambiguous.at("/viewAdoptionByRecord/current-neutral/0/status").asText())
        .isNotEqualTo("APPLY");
    receipts.remove(receipts.size() - 1);
    ((ObjectNode) receipts.get(0)).put("target", "different-record");
    ObjectNode wrongTarget = JSON.createObjectNode();
    projection.invoke(null, wrongTarget, derived, plan);
    assertThat(wrongTarget.at("/viewAdoptionByRecord/current-neutral/0/status").asText())
        .isEqualTo("UNAVAILABLE");
    ((ObjectNode) receipts.get(0)).put("target", "saved-neutral");
    ((ObjectNode) decisions.get(0)).put("targetDefinitionRef", "priorView/different-definition");
    ObjectNode wrongEndpoint = JSON.createObjectNode();
    projection.invoke(null, wrongEndpoint, derived, plan);
    assertThat(wrongEndpoint.at("/viewAdoptionByRecord/current-neutral/0/status").asText())
        .isEqualTo("UNAVAILABLE");
    receipts.removeAll();
    ObjectNode absent = JSON.createObjectNode();
    projection.invoke(null, absent, derived, plan);
    assertThat(absent.at("/viewAdoptionByRecord/current-neutral/0/status").asText())
        .isEqualTo("UNAVAILABLE");
  }

  @Test
  void queryOperationAndScopedFiltersReachActualHtmlData() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode relation = (ObjectNode) source.at("/effectiveCatalog/relations/0");
    relation.put("operation", "QUERY"); relation.put("relationFacet", "field-reference");
    relation.putArray("filters").addObject().put("kind", "QUERY_DYNAMIC_FILTER")
        .put("when", "optionalFlag").put("expression", "x.active=1").put("optional", true);
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    JsonNode data = embeddedData(html);
    assertThat(data.at("/relationPresentation/relation-hub-loop-a/operation").asText()).isEqualTo("QUERY");
    assertThat(data.at("/relations/0/filters/0/when").asText()).isEqualTo("optionalFlag");
    assertThat(html).contains("查询关联方向", "本动作执行条件（不代表审批前提）", "LEFT JOIN最终是否保留空关联");
  }

  @Test
  void comparisonMenuIsAReferenceIndexAndDoesNotExposePrivateInput() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode completion = source.putObject("semanticRelationCompletion");
    completion.put("schemaVersion", "ontology-semantic-relation-completion-v1");
    completion.put("privateRaw", "PRIVATE_COMPLETION_RAW");
    ObjectNode candidate = completion.putArray("comparisonCandidates").addObject();
    candidate.put("currentRecordRef", "relation-hub-loop-a"); candidate.put("recordRef", "relation-hub-loop-b");
    candidate.put("status", "COMPARISON_ONLY"); candidate.putArray("matchFields").add("opaque_field");
    candidate.putObject("record").put("name", "Stored counterpart").put("raw", "PRIVATE_CANDIDATE_RAW");
    String html = new OntologyCatalogRenderer().htmlBusinessView(source);
    JsonNode data = embeddedData(html);
    assertThat(data.at("/semanticRelationCompletion/comparisonCandidates/0/recordRef").asText())
        .isEqualTo("relation-hub-loop-b");
    assertThat(data.at("/semanticRelationCompletion/comparisonCandidates/0/record").size()).isEqualTo(1);
    assertThat(html).doesNotContain("PRIVATE_COMPLETION_RAW", "PRIVATE_CANDIDATE_RAW");
  }

  @Test
  void nullDirectionIsNotRenderedAsAnInventedBusinessFlow() throws Exception {
    ObjectNode source = derivedView();
    ObjectNode relation = (ObjectNode) source.at("/effectiveCatalog/relations/0");
    relation.putNull("flowFrom"); relation.putNull("flowTo");
    relation.putObject("businessDirection").putNull("fromRef").putNull("toRef");
    JsonNode browser = embeddedData(new OntologyCatalogRenderer().htmlBusinessView(source));
    assertThat(browser.at("/relationPresentation/relation-hub-loop-a").has("businessDirection")).isFalse();
    assertThat(relation.path("businessDirection").path("fromRef").isNull()).isTrue();
  }

  private static ObjectNode derivedView() {
    ObjectNode result = JSON.createObjectNode().put("schemaVersion", "ontology-derived-view-v1");
    ObjectNode effective = result.putObject("effectiveCatalog");
    effective
        .putArray("records")
        .addObject()
        .put("key", "candidate-shadow-type")
        .put("name", "Candidate shadow type")
        .put("raw", "PRIVATE_RENDERER_RAW")
        .put("privateReview", "PRIVATE_REVIEW_STATE")
        .put("sourcePath", "/Users/fixture/private-source");
    effective
        .putArray("objects")
        .add(object("type-hub", "Workspace", "property-hub-code", "detail-hub-row"))
        .add(object("type-transfer", "Transfer", "property-transfer-code", "detail-transfer-row"))
        .add(object("type-archive", "Archive", "property-archive-code", "detail-archive-row"));
    effective
        .putArray("relations")
        .add(relation("relation-hub-loop-a", "edge-hub-loop-a"))
        .add(relation("relation-hub-loop-b", "edge-hub-loop-b"));
    effective
        .putArray("scopes")
        .addObject()
        .put("key", "scope-hub")
        .putArray("relationRefs")
        .add("relation-hub-loop-a");
    effective.putArray("scenarios");
    effective
        .putObject("presentation")
        .putArray("contents")
        .add(named("content-overview", "Summary view"));
    ObjectNode graph = effective.putObject("overviewGraph");
    graph.putArray("nodes").add(named("type-hub", "Workspace"));
    graph.withArray("nodes").add(named("type-transfer", "Transfer"));
    graph.withArray("nodes").add(named("type-archive", "Archive"));
    graph
        .putArray("edges")
        .add(graphEdge("edge-hub-loop-a", "relation-hub-loop-a"))
        .add(graphEdge("edge-hub-loop-b", "relation-hub-loop-b"));

    ObjectNode presentation = result.putObject("presentationData");
    ArrayNode typeViews = presentation.putArray("typeViews");
    typeViews.add(typeView("type-hub", "Workspace", "property-hub-code", "detail-hub-row"));
    typeViews.add(
        typeView("type-transfer", "Transfer", "property-transfer-code", "detail-transfer-row"));
    typeViews.add(
        typeView("type-archive", "Archive", "property-archive-code", "detail-archive-row"));
    ObjectNode normalized = presentation.putObject("normalizedRecords");
    normalized.putArray("actions").add(named("action-record", "record transfer"));
    normalized.putArray("rules").add(named("rule-enabled", "transfer is enabled"));
    normalized.putArray("measures").add(named("measure-count", "transfer count"));
    normalized.putArray("metrics").add(metric("metric-capacity-delta", "Metric-only summary"));
    normalized.putArray("dimensions").add(named("dimension-period", "period"));
    normalized.putArray("properties").add(named("property-reference", "reference code"));
    return result;
  }

  private static ObjectNode object(String key, String name, String propertyKey, String detailKey) {
    ObjectNode object =
        JSON.createObjectNode().put("key", key).put("name", name).put("kind", "OBJECT");
    object.putArray("properties").add(named(propertyKey, name + " code"));
    object.putArray("detailLines").add(named(detailKey, name + " detail"));
    return object;
  }

  private static ObjectNode typeView(
      String key, String name, String propertyKey, String detailKey) {
    ObjectNode view = JSON.createObjectNode().put("key", key).put("name", name);
    view.putArray("properties").add(named(propertyKey, name + " code"));
    view.putArray("detailLines").add(named(detailKey, name + " detail"));
    view.putArray("facets").addObject().put("key", key + "-definition");
    view.putArray("contents");
    return view;
  }

  private static ObjectNode relation(String key, String edgeKey) {
    ObjectNode relation =
        JSON.createObjectNode()
            .put("key", key)
            .put("name", "Workspace records a transfer")
            .put("from", "type-hub")
            .put("to", "type-hub");
    relation
        .putArray("connections")
        .addObject()
        .put("holderRef", "type-hub")
        .put("holderField", "hubTransferRef")
        .put("targetRef", "type-hub")
        .put("targetIdentityField", "hubIdentity");
    relation.putArray("conditions").addObject().put("text", "transfer is enabled");
    relation.putArray("actions").add(named("action-record", "record transfer"));
    relation.putArray("results").add(named("result-reference", "transfer reference saved"));
    relation.put("edgeKey", edgeKey);
    return relation;
  }

  private static ObjectNode graphEdge(String key, String relationKey) {
    return JSON.createObjectNode()
        .put("key", key)
        .put("relationKey", relationKey)
        .put("from", "type-hub")
        .put("to", "type-hub");
  }

  private static ObjectNode named(String key, String name) {
    return JSON.createObjectNode().put("key", key).put("name", name);
  }

  private static ObjectNode metric(String key, String name) {
    return JSON.createObjectNode()
        .put("key", key)
        .put("name", name)
        .put("formula", "count(transfers)");
  }

  private static JsonNode embeddedData(String html) throws Exception {
    Matcher matcher = EMBEDDED_JSON.matcher(html);
    assertThat(matcher.find()).as("HTML embeds a JSON reader dataset").isTrue();
    return JSON.readTree(matcher.group(1));
  }

  private static String firstPanelTab(String html) {
    Matcher matcher = PANEL_TABS.matcher(html);
    assertThat(matcher.find()).as("HTML has a first panorama navigation item").isTrue();
    return matcher.group(1);
  }

  private static String pageScript(String html) {
    int scriptStart = html.indexOf("<script>");
    int scriptEnd = html.indexOf("</script>", scriptStart);
    assertThat(scriptStart).isGreaterThanOrEqualTo(0);
    assertThat(scriptEnd).isGreaterThan(scriptStart);
    return html.substring(scriptStart, scriptEnd);
  }

  private static List<String> stringValues(JsonNode array) {
    List<String> values = new java.util.ArrayList<>();
    array.elements().forEachRemaining(value -> values.add(value.asText()));
    return values;
  }

  private static List<String> directKeys(JsonNode array) {
    List<String> values = new java.util.ArrayList<>();
    array.elements().forEachRemaining(value -> values.add(value.path("key").asText()));
    return values;
  }
}
