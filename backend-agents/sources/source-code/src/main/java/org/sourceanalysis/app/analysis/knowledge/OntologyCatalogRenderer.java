package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Deterministic, fact-free presentation of an already published candidate catalog. */
public final class OntologyCatalogRenderer {
  private static final Set<String> ENTITY =
      Set.of("objectTypes", "properties", "relations", "identityCandidates");
  private static final Set<String> PROCESS = Set.of("processes", "actions", "rules");
  private static final Set<String> MEASURE = Set.of("measures", "metrics", "dimensions");
  private static final Set<String> BROWSER_RECORD_FIELDS =
      Set.of(
          "key",
          "id",
          "name",
          "label",
          "title",
          "meaning",
          "businessMeaning",
          "businessUnit",
          "description",
          "kind",
          "type",
          "category",
          "role",
          "state",
          "candidateState",
          "adopted",
          "adoptionState",
          "sourceReviewState",
          "sourceReviewed",
          "formalState",
          "certainty",
          "definition",
          "definitions",
          "identity",
          "identityCandidates",
          "attributes",
          "properties",
          "propertyRefs",
          "detailLines",
          "detailLineRefs",
          "documentRef",
          "ownerRef",
          "ownerRefs",
          "ownerObjectRef",
          "ownerEntityRef",
          "owners",
          "parentRef",
          "objectRef",
          "objectRefs",
          "participantObjectRefs",
          "subjectRefs",
          "targetRef",
          "targetObjectRef",
          "observedObjectRef",
          "productRef",
          "goodsRef",
          "warehouseRef",
          "sourceWarehouseRef",
          "targetWarehouseRef",
          "sourceLineRef",
          "quantityRef",
          "from",
          "to",
          "originalFrom",
          "originalTo",
          "lineRef",
          "relationKey",
          "businessDirection",
          "referenceDirection",
          "referenceFrom",
          "referenceTo",
          "originalPath",
          "connectionFields",
          "fields",
          "connections",
          "source",
          "target",
          "constraints",
          "conditions",
          "rejectionConditions",
          "businessRules",
          "actions",
          "actionRefs",
          "results",
          "outcomes",
          "effects",
          "rules",
          "ruleRefs",
          "processRef",
          "processRefs",
          "appliesTo",
          "participants",
          "changes",
          "transitions",
          "targets",
          "targetRefs",
          "inputs",
          "inputRefs",
          "outputs",
          "outputRefs",
          "measures",
          "measureRefs",
          "metrics",
          "metricRefs",
          "dimensions",
          "dimensionRefs",
          "operands",
          "operandRefs",
          "operandKinds",
          "operator",
          "expression",
          "formula",
          "formulaLabel",
          "formulaExpression",
          "formulaInputs",
          "formulaRefs",
          "calculation",
          "field",
          "fieldRef",
          "fieldConnections",
          "value",
          "valueType",
          "unit",
          "grain",
          "time",
          "stage",
          "filters",
          "boundaries",
          "limitations",
          "exceptions",
          "usage",
          "objectScope",
          "quantityKind",
          "actor",
          "when",
          "condition",
          "result",
          "outcome",
          "text",
          "message",
          "mechanism",
          "mechanismBackground",
          "reason",
          "reasonCode",
          "explanation",
          "assessment",
          "targetKey",
          "refs",
          "recordRefs",
          "sourceRefs",
          "statementRefs",
          "evidenceRefs");
  private static final Set<String> BROWSER_ISSUE_FIELDS =
      Set.of(
          "key",
          "category",
          "code",
          "assessment",
          "description",
          "reason",
          "reasonCode",
          "message",
          "explanation",
          "problem",
          "targetKey",
          "refs",
          "recordRefs",
          "sourceRefs",
          "statementRefs",
          "evidenceRefs",
          "state");
  private static final Set<String> BROWSER_SCOPE_FIELDS =
      Set.of("key", "name", "recordKeys", "objectRefs");
  private static final List<String> BROWSER_CATEGORIES =
      List.of(
          "documents",
          "objects",
          "properties",
          "relations",
          "actions",
          "rules",
          "measures",
          "metrics",
          "dimensions",
          "processes",
          "effects");

  public String markdown(ObjectNode catalog, ObjectNode admission) {
    List<Entry> entries = entries(catalog);
    OntologyAdmissionDecision decision = OntologyAdmissionDecision.fromJson(admission);
    StringBuilder out = new StringBuilder("# Ontology catalog\n\n");
    out.append("Publication state: ")
        .append(catalog.path("publicationState").asText())
        .append("\n");
    out.append("Admission: ")
        .append(decision.decision())
        .append(" / ")
        .append(decision.reviewBasis())
        .append("\n\n");
    section(out, "Entity relations", entries, ENTITY);
    section(out, "Process dependencies", entries, PROCESS);
    section(out, "Measure and metric dependencies", entries, MEASURE);
    out.append("## Details\n\n");
    for (Entry entry : entries) {
      out.append("- ")
          .append(entry.category)
          .append(" `")
          .append(entry.id)
          .append("`: ")
          .append(entry.label)
          .append(" [")
          .append(entry.state)
          .append("] taskRef=")
          .append(entry.taskRef)
          .append("\n  - typedRecord: `")
          .append(entry.record)
          .append("`\n");
    }
    return out.toString();
  }

  public String html(ObjectNode catalog, ObjectNode admission) {
    String markdown = markdown(catalog, admission);
    return "<!doctype html><html><head><meta charset=\"utf-8\"><title>Ontology catalog</title>"
        + "<style>body{font-family:system-ui;margin:2rem}pre{white-space:pre-wrap}.mermaid{background:#fafafa;padding:1rem}</style>"
        + "</head><body><h1>Ontology catalog</h1><pre>"
        + html(markdown)
        + "</pre></body></html>";
  }

  /**
   * Renders the typed refined catalog through the one reading projection used by the interactive
   * view. It does not select candidates, infer an absent parent, or turn a source-address match
   * into business admission.
   */
  public String markdownRefined(OntologyRefinementInput.EffectiveCatalog catalog) {
    ObjectNode view = OntologyReadingProjection.project(catalog);
    StringBuilder out = new StringBuilder("# Refined ontology reading\n\n");
    out.append("## Overview\n\n");
    out.append("- Documents: ").append(view.path("documents").size()).append('\n');
    out.append("- Other types: ").append(view.path("objects").size()).append('\n');
    out.append("- Active relationships: ").append(view.path("relations").size()).append('\n');
    out.append("- Isolated or review items: ")
        .append(view.path("issues").size() + view.path("isolated").size())
        .append("\n\n");
    refinedSection(out, "Types", view.path("documents"), view.path("objects"));
    refinedSection(out, "Relationships", view.path("relations"));
    refinedSection(out, "Rules", view.path("rules"));
    refinedSection(out, "Measures", view.path("measures"));
    refinedSection(out, "Metrics", view.path("metrics"));
    refinedSection(out, "Dimensions", view.path("dimensions"));
    out.append(
        "## Source and administrative items\n\n<details>\n<summary>Show retained source, candidate, and issue records</summary>\n\n");
    appendJson(out, "issues", view.path("issues"));
    appendJson(out, "isolated", view.path("isolated"));
    appendJson(out, "candidate records", view.path("projectionData").path("candidateRecords"));
    appendJson(out, "unadopted records", view.path("projectionData").path("unadoptedRecords"));
    out.append("</details>\n");
    return out.toString();
  }

  /**
   * Produces a self-contained reader page from exactly the data returned by {@link
   * OntologyReadingProjection#project(OntologyRefinementInput.EffectiveCatalog)}. The page has no
   * provider call, network dependency, business dictionary, or hidden fixed business content.
   */
  public String htmlRefined(OntologyRefinementInput.EffectiveCatalog catalog) {
    return htmlProjected(OntologyReadingProjection.project(catalog));
  }

  /** Renders one published V7 derived view; historical refined renderers remain unchanged. */
  public String htmlBusinessView(ObjectNode catalog) {
    return businessHtml(publicBusinessDataset(catalog));
  }

  /** Adds presentation-only decisions from the already authenticated current-view context. */
  public String htmlBusinessView(
      ObjectNode catalog, OntologyBusinessViewImport.VerifiedCurrentBusinessView verified) {
    ObjectNode plan = verified.adoptionPlan();
    if (plan == null) return htmlBusinessView(catalog);
    String digest = OntologyPublicationSupport.sha256Hex(
        new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
            .encodeCanonical(plan).copyToByteArray());
    if (!digest.equals(catalog.path("adoptionPlanSha256").asText())
        || !catalog.path("handoffCheckpoint")
            .equals(OntologyPublicationSupport.metadataNode(verified.handoffCheckpoint())))
      throw new IllegalArgumentException("BUSINESS_VIEW_PRESENTATION_BINDING_INVALID");
    ObjectNode dataset = publicBusinessDataset(catalog);
    // The public catalog intentionally omits originalRecord. Use its authenticated private
    // counterpart for exact identities; only the small status summary reaches the page.
    appendViewAdoptionStatus(dataset, verified.derivedView(), plan);
    return businessHtml(dataset);
  }

  private static String businessHtml(ObjectNode dataset) {
    return businessTemplate()
        .replace("/*__DATA__*/", jsonForScript(dataset))
        .replace("<!--__GRAPH__-->", serverGraph(dataset));
  }

  /** Renders a verified fresh candidate view with explicit unresolved-reference notices. */
  public String htmlFreshCandidateView(ObjectNode derived) {
    ObjectNode dataset = publicBusinessDataset(derived);
    ObjectNode effective = derived.path("effectiveCatalog") instanceof ObjectNode value
        ? value : JsonNodeFactory.instance.objectNode();
    for (String field : List.of("objects", "relations"))
      dataset.set(field, freshBusinessValue(effective.path(field)));
    dataset.set("scopes", freshBusinessValue(effective.path("scopes")));
    ((ObjectNode) dataset.path("effectiveCatalog"))
        .set("records", freshBusinessValue(effective.path("records")));
    ObjectNode normalized = (ObjectNode) dataset.path("normalizedRecords");
    for (String field : List.of("objects", "relations", "properties", "actions", "rules",
        "measures", "metrics", "dimensions", "processes", "effects")) {
      JsonNode values = derived.path("presentationData").path("normalizedRecords").path(field);
      if (values.isArray()) normalized.set(field, freshBusinessValue(values));
    }
    dataset.set("graph", freshBusinessValue(effective.path("overviewGraph")));
    ArrayNode notices = dataset.putArray("issues");
    for (JsonNode item : derived.path("issues")) {
      if (!(item instanceof ObjectNode issue)) continue;
      String code = issue.path("code").asText();
      String ref = issue.path("recordRef").asText();
      if (!code.matches("[A-Z0-9_]+") || !ref.matches("[A-Za-z0-9:_-]*")) continue;
      notices.addObject().put("code", code).put("recordRef", ref);
    }
    StringBuilder section = new StringBuilder("<h3>待核问题</h3><ul>");
    for (JsonNode notice : notices)
      section.append("<li>").append(html(notice.path("code").asText()))
          .append(" · ").append(html(notice.path("recordRef").asText())).append("</li>");
    section.append("</ul>");
    String formulaDetail = "if(r.formula||r.formulaLabel)h+=`<h3>计算公式</h3><p>${esc(typeof r.formula==='string'?r.formula:r.formulaLabel||r.formula.expression||'')}</p>`;";
    String template = businessTemplate();
    if (!template.contains(formulaDetail)) throw new IllegalStateException("BUSINESS_VIEW_FORMULA_TEMPLATE_INVALID");
    template = template
        .replace(formulaDetail, """
            if(r.formula||r.formulaLabel||r.operator){
              const f=r.formula&&typeof r.formula==='object'?r.formula:{};
              const sourceExpression=f.sourceExpression&&f.sourceExpression.state==='KNOWN'&&typeof f.sourceExpression.value==='string'?f.sourceExpression.value:'';
              const e=typeof r.formula==='string'?r.formula:(r.formulaLabel||f.expression||sourceExpression||'');
              if(e)h+=`<h3>计算公式</h3><p>${esc(e)}</p>`;
              else h+='<h3>计算公式</h3><p>未保存公式表达式。</p>';
              if(f.operator||r.operator)h+=`<h3>计算操作</h3><p>${esc(f.operator||r.operator)}</p>`;
              if(f.explanation)h+=`<h3>计算说明</h3><p>${esc(f.explanation)}</p>`;
              const bindings=arr(f.operands).map(x=>x&&x.binding).filter(Boolean);
              if(bindings.length)h+=`<h3>输入绑定</h3><pre>${esc(JSON.stringify(bindings,null,2))}</pre>`;
            }
            """)
        .replace("<h3>经核语句</h3>", section + "<h3>经核语句</h3>")
        .replace("if(r.from||r.to){", """
            if(r.description)h+=`<p>${esc(r.description)}</p>`;
            for(const [field,title] of [['identities','身份'],['instanceLocator','实例定位'],['field','字段'],['mechanism','机制'],['carrier','连接字段'],['cardinality','关系基数'],['reference','来源引用'],['handoff','承接'],['linkAssessment','联系判断']]){
              if(r[field]!==undefined&&r[field]!==null)h+=`<h3>${esc(title)}</h3><pre>${esc(typeof r[field]==='string'?r[field]:JSON.stringify(r[field],null,2))}</pre>`;
            }
            if(r.from||r.to){
            """);
    return template.replace("/*__DATA__*/", jsonForScript(dataset))
        .replace("<!--__GRAPH__-->", serverGraph(dataset));
  }

  private static final Set<String> FRESH_BUSINESS_FIELDS = Set.of(
      "businessName", "businessQuestion", "responsibility", "identities", "identityKind", "instanceLocator",
      "modelingKind", "uniqueness", "generation", "usages", "dataType", "propertyKind",
      "valueDomain", "default", "readConditions", "writeConditions", "discriminator",
      "behavior", "carrier", "cardinality", "minimum", "maximum", "count", "scope",
      "reference", "handoff", "linkAssessment", "holderSide", "fieldPath", "targetIdentity",
      "guard", "selection", "assignment", "request", "javaBinding", "writeBindingKey",
      "gaps", "sourceContribution", "currentUse", "businessOutcome", "context",
      "scopeExpression", "taskRef", "ref", "fromEntityRef", "toEntityRef", "parentEntity",
      "typeValues", "pageConditions", "sourceBinding", "targetBinding", "targetIdentityField",
      "sourceExpression");
  private static final Set<String> FRESH_PRIVATE_FIELDS = Set.of(
      "evidence", "sourceEvidence", "sourceFacets", "support", "quote", "contextBefore",
      "contextAfter", "rawBytes", "rawArtifacts", "readingResult", "actualInput");

  private static JsonNode freshBusinessValue(JsonNode value) {
    if (value.isArray()) {
      ArrayNode result = JsonNodeFactory.instance.arrayNode();
      value.forEach(child -> result.add(freshBusinessValue(child)));
      return result;
    }
    if (value instanceof ObjectNode source) {
      ObjectNode result = JsonNodeFactory.instance.objectNode();
      source.fields().forEachRemaining(entry -> {
        String key = entry.getKey();
        if ("binding".equals(key) && entry.getValue() instanceof ObjectNode binding) {
          ObjectNode safe = result.putObject("binding");
          for (String field : List.of("kind", "expression"))
            if (binding.has(field)) safe.set(field, freshBusinessValue(binding.get(field)));
          if (binding.path("context") instanceof ObjectNode context && context.has("scopeExpression"))
            safe.putObject("context").set("scopeExpression", freshBusinessValue(context.get("scopeExpression")));
        } else if ("path".equals(key) && entry.getValue().isTextual()
            && entry.getValue().textValue().matches("^/(ontology|entityDetails|comparisons|linkResults)/[^\\s]*$"))
          result.set(key, entry.getValue().deepCopy());
        else if (!FRESH_PRIVATE_FIELDS.contains(key)
            && (BUSINESS_FIELDS.contains(key) || FRESH_BUSINESS_FIELDS.contains(key)))
          result.set(key, freshBusinessValue(entry.getValue()));
      });
      normalizeBusinessKey(result);
      return result;
    }
    if (value.isTextual()) {
      String text = value.textValue();
      if (text.startsWith("/") || text.contains("/Users/") || text.contains("/private/")
          || text.contains(".workspace/") || text.matches(".*[A-Za-z]:[\\\\/].*"))
        return JsonNodeFactory.instance.nullNode();
    }
    return value.deepCopy();
  }

  /** Reads the same public V7 derived dataset as the interactive view. */
  public String markdownBusinessView(ObjectNode catalog) {
    ObjectNode data = publicBusinessDataset(catalog);
    StringBuilder out = new StringBuilder("# 业务本体全景\n\n");
    out.append("## 来源与状态\n\n");
    appendBusinessValue(out, "目录版本", data.path("schemaVersion"), 0);
    appendBusinessValue(out, "来源", data.path("sourceBasis"), 0);
    appendBusinessValue(out, "成员出处", data.path("memberEvidence"), 0);
    businessMarkdownSection(out, "业务对象", businessObjects(data, "BUSINESS"));
    businessMarkdownSection(out, "单据与资料内容", businessObjects(data, "CONTENT"));
    businessMarkdownSection(out, "统计与观察", businessObjects(data, "OBSERVATION"));
    businessMarkdownSection(out, "支持资料", businessObjects(data, "SUPPORTING"));
    ArrayNode displayedRelations = data.arrayNode();
    Set<String> groupedMembers = new java.util.HashSet<>();
    for (JsonNode group : data.path("semanticCorrespondenceResolution").path("displayGroups"))
      if (group.path("applied").asBoolean()) for (JsonNode member : group.path("memberRefs"))
        if (!member.equals(group.path("primaryRef"))) groupedMembers.add(member.asText());
    for (JsonNode relation : data.path("relations"))
      if (!groupedMembers.contains(relation.path("id").asText(relation.path("key").asText()))) displayedRelations.add(relation);
    businessMarkdownSection(out, "业务关系", displayedRelations);
    businessMarkdownSection(out, "关系显示归组与独立条件", data.path("semanticCorrespondenceResolution").path("displayGroups"));
    businessMarkdownSection(out, "按角色组织的关系及共同约束", data.path("semanticCorrespondenceResolution").path("relationRoleGroups"));
    businessMarkdownSection(out, "单量说明与共同上下文", data.path("semanticCorrespondenceResolution").path("quantityPresentations"));
    businessMarkdownSection(out, "跨来源对应与适用范围", data.path("semanticCorrespondenceResolution").path("typeScopeAssessments"));
    businessMarkdownSection(out, "本量口径与可比边界", data.path("semanticCorrespondenceResolution").path("quantityComparability"));
    businessMarkdownSection(out, "条件按操作区分", data.path("semanticCorrespondenceResolution").path("effectConditions"));
    businessMarkdownSection(out, "业务范围", data.path("scopes"));
    businessMarkdownSection(out, "业务场景", data.path("scenarios"));
    businessMarkdownSection(out, "类型视图", data.path("typeViews"));
    businessMarkdownSection(out, "类型视图关系", data.path("typeRelations"));
    businessMarkdownSection(out, "经核语句", data.path("latestReviewed"));
    for (String kind :
        List.of(
            "properties",
            "actions",
            "rules",
            "measures",
            "metrics",
            "dimensions",
            "processes",
            "effects")) {
      businessMarkdownSection(
          out,
          switch (kind) {
            case "properties" -> "属性";
            case "actions" -> "动作";
            case "rules" -> "规则";
            case "measures" -> "基础量";
            case "metrics" -> "指标";
            case "dimensions" -> "维度";
            case "processes" -> "过程";
            default -> "业务影响";
          },
          businessCategory(data, kind));
    }
    return out.toString();
  }

  private static JsonNode businessObjects(ObjectNode data, String group) {
    JsonNode objects = data.path("objects");
    boolean classified = false;
    for (JsonNode object : objects) if (object.path("displayRole").isTextual()) classified = true;
    ArrayNode selected = JsonNodeFactory.instance.arrayNode();
    for (JsonNode object : objects) {
      String role = object.path("displayRole").asText();
      boolean match =
          !classified
              ? "BUSINESS".equals(group)
              : "SUPPORTING".equals(group)
                  ? !Set.of("BUSINESS", "CONTENT", "OBSERVATION").contains(role)
                  : group.equals(role);
      if (match) selected.add(object.deepCopy());
    }
    return selected;
  }

  private static JsonNode businessCategory(ObjectNode data, String kind) {
    JsonNode records = data.path("effectiveCatalog").path("records");
    if (records.isArray() && !records.isEmpty()) {
      ArrayNode selected = JsonNodeFactory.instance.arrayNode();
      for (JsonNode record : records) {
        if (kind.equals(record.path("kind").asText())) selected.add(record.deepCopy());
      }
      return selected;
    }
    return data.path("normalizedRecords").path(kind);
  }

  private static ObjectNode publicBusinessDataset(ObjectNode catalog) {
    ObjectNode dataset = businessBrowserDataset(businessDerived(catalog));
    if (!dataset.has("sourceBasis") && catalog.path("sourceBasis").isObject()) {
      dataset.set("sourceBasis", businessValue(catalog.path("sourceBasis")));
    }
    return dataset;
  }

  private static void businessMarkdownSection(StringBuilder out, String title, JsonNode records) {
    out.append("\n## ").append(title).append("\n\n");
    if (!records.isArray() || records.isEmpty()) {
      out.append("当前范围没有此类内容。\n");
      return;
    }
    for (JsonNode record : records) {
      String label =
          record.path("name").asText(record.path("title").asText(record.path("key").asText()));
      out.append("### ").append(label.replace("\n", " ")).append("\n\n");
      appendBusinessValue(out, "记录", record, 0);
      out.append('\n');
    }
  }

  private static void appendBusinessValue(
      StringBuilder out, String name, JsonNode value, int depth) {
    if (value == null || value.isMissingNode() || value.isNull()) return;
    String indent = "  ".repeat(depth);
    if (value.isValueNode()) {
      out.append(indent)
          .append("- ")
          .append(name)
          .append("：")
          .append(value.asText().replace("\n", " "))
          .append('\n');
    } else if (!value.isEmpty()) {
      out.append(indent).append("- ").append(name).append("：\n");
      if (value.isArray()) {
        for (JsonNode child : value) appendBusinessValue(out, "项", child, depth + 1);
      } else {
        value
            .fields()
            .forEachRemaining(
                field -> appendBusinessValue(out, field.getKey(), field.getValue(), depth + 1));
      }
    }
  }

  private static ObjectNode businessDerived(ObjectNode value) {
    if (value.path("derivedView") instanceof ObjectNode derived) return derived;
    return value;
  }

  private static String businessTemplate() {
    String resource = "/org/sourceanalysis/app/analysis/knowledge/business-view-v6.html";
    try (InputStream input = OntologyCatalogRenderer.class.getResourceAsStream(resource)) {
      if (input == null) throw new IllegalStateException("BUSINESS_VIEW_TEMPLATE_UNAVAILABLE");
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) {
      throw new IllegalStateException("BUSINESS_VIEW_TEMPLATE_UNREADABLE", failure);
    }
  }

  private static final Set<String> BUSINESS_FIELDS = businessFields();

  private static Set<String> businessFields() {
    Set<String> fields = new LinkedHashSet<>(BROWSER_RECORD_FIELDS);
    fields.addAll(
        List.of(
            "displayRole",
            "contentParent",
            "contentRefs",
            "contentRecordRefs",
            "relationRefs",
            "facets",
            "definitionFacets",
            "sourceFacets",
            "primaryFacet",
            "relationFacet",
            "flowFrom",
            "flowTo",
            "intermediateRefs",
            "projectionDestination",
            "holderRef",
            "holderField",
            "targetIdentityField",
            "fromRef",
            "toRef",
            "operationScope",
            "contents",
            "displayProperties",
            "referenceProperties",
            "author",
            "sourceVersionId",
            "sourceVersion",
            "sourceRef",
            "authority",
            "origin",
            "cause",
            "operation",
            "optional",
            "edgeKey",
            "recordRef",
            "nodeRefs",
            "coreNodeRefs",
            "omittedRefs",
            "contentRelationRefs",
            "omittedRelationRefs",
            "catalogRefs",
            "graphicalRecordRefs",
            "coreObjects",
            "sourceObjects",
            "object",
            "objects",
            "records",
            "relations",
            "scenarios",
            "scopes",
            "steps",
            "graph",
            "nodes",
            "edges",
            "view",
            "members",
            "sourceObjects",
            "fieldLinks",
            "stored",
            "targetStored",
            "level",
            "businessConditions",
            "businessRejections",
            "businessActions",
            "businessResults",
            "displayDirection",
            "storedDirection",
            "fromTypeKey",
            "toTypeKey",
            "limits",
            "claim",
            "model",
            "schemaVersion",
            "snapshotId",
            "version",
            "mainObjectRefs",
            "supportObjectRefs",
            "referenceObjectRefs",
            "observationRefs",
            "contextRefs",
            "technicalRefs",
            "typeViews",
            "symbol",
            "filters",
            "support",
            "people",
            "finance",
            "warehouses",
            "goods",
            "business"));
    return Set.copyOf(fields);
  }

  private static ObjectNode businessBrowserDataset(ObjectNode derived) {
    ObjectNode dataset = JsonNodeFactory.instance.objectNode();
    if (derived.path("semanticCorrespondenceResolution").isObject()) {
      JsonNode resolution = derived.path("semanticCorrespondenceResolution");
      if (!Set.of("ontology-semantic-correspondence-resolution-v1", "ontology-semantic-correspondence-resolution-v2", "ontology-semantic-correspondence-resolution-v3", "ontology-semantic-correspondence-resolution-v4", "ontology-semantic-correspondence-resolution-v5", "ontology-semantic-correspondence-resolution-v6", "ontology-semantic-correspondence-resolution-v7").contains(resolution.path("schemaVersion").asText()))
        throw new IllegalArgumentException("unsupported correspondence presentation");
      OntologyCatalogPublisher.requireCurrentPublicSafety(resolution, "/semanticCorrespondenceResolution");
      dataset.set("semanticCorrespondenceResolution", resolution.deepCopy());
    }
    if (derived.path("semanticRelationCompletion").isObject()) {
      JsonNode completion = derived.path("semanticRelationCompletion");
      if (!"ontology-semantic-relation-completion-v1".equals(completion.path("schemaVersion").asText()))
        throw new IllegalArgumentException("unsupported relation completion presentation");
      ObjectNode index = dataset.putObject("semanticRelationCompletion");
      index.put("schemaVersion", completion.path("schemaVersion").asText());
      ArrayNode candidates = index.putArray("comparisonCandidates");
      for (JsonNode candidate : completion.path("comparisonCandidates")) {
        ObjectNode row = candidates.addObject();
        for (String field : List.of("currentRecordRef", "recordRef", "status"))
          row.put(field, candidate.path(field).asText());
        ArrayNode fields = row.putArray("matchFields");
        for (JsonNode field : candidate.path("matchFields")) if (field.isTextual()) fields.add(field.asText());
        row.putObject("record").put("name", candidate.path("record").path("name").asText());
      }
      OntologyCatalogPublisher.requireCurrentPublicSafety(index, "/semanticRelationCompletion");
    }
    dataset.put("schemaVersion", fieldText(derived, "schemaVersion"));
    JsonNode effective = derived.path("effectiveCatalog");
    JsonNode presentation = derived.path("presentationData");
    // The former finite metric-only publication remains readable during the transition.
    if (!presentation.isObject() && effective.path("data").isObject())
      presentation = effective.path("data");
    copyBusinessArray(dataset, "objects", effective.path("objects"), false);
    copyBusinessArray(dataset, "relations", effective.path("relations"), false);
    copyBusinessArray(dataset, "typeViews", presentation.path("typeViews"), false);
    copyBusinessArray(dataset, "typeRelations", presentation.path("relations"), false);
    copyReviewedStatements(dataset, presentation.path("latestReviewed"));
    copyBusinessArray(dataset, "scopes", effective.path("scopes"), false);
    copyBusinessArray(dataset, "scenarios", effective.path("scenarios"), false);
    ObjectNode safeEffective = dataset.putObject("effectiveCatalog");
    ArrayNode readingRecords=dataset.arrayNode();
    for(JsonNode original:effective.path("records"))if(original.isObject())
      readingRecords.add(OntologyRelationSemanticCompletion.quantityReadingRecord(original,derived.path("semanticCorrespondenceResolution")));
    copyBusinessArray(safeEffective, "records", readingRecords, true);
    ObjectNode normalized = dataset.putObject("normalizedRecords");
    for (String category :
        List.of(
            "objects",
            "relations",
            "properties",
            "actions",
            "rules",
            "measures",
            "metrics",
            "dimensions",
            "processes",
            "effects")) {
      JsonNode rows = presentation.path("normalizedRecords").path(category);
      if (!rows.isArray()) {
        ArrayNode selected = JsonNodeFactory.instance.arrayNode();
        for (JsonNode row : safeEffective.path("records")) {
          String kind = row.path("kind").asText();
          if (category.equals(kind) || ("relations".equals(category) && "links".equals(kind)))
            selected.add(row);
        }
        rows = selected;
      }
      copyBusinessArray(normalized, category, rows, false);
    }
    if (effective.path("presentation").isObject())
      dataset.set("presentation", businessValue(effective.path("presentation")));
    if (effective.path("overviewContext").isObject())
      dataset.set("overviewContext", businessValue(effective.path("overviewContext")));
    if (derived.path("memberEvidence").isArray()) {
      ArrayNode evidence = (ArrayNode) businessValue(derived.path("memberEvidence"));
      for (int i = 0; i < evidence.size(); i++) {
        JsonNode original = derived.path("memberEvidence").path(i);
        if (!"ontology-protected-change-evidence-v1".equals(original.path("schemaVersion").asText())
            || !"PROTECTED_CHANGE_EVIDENCE".equals(original.path("authority").asText())) continue;
        ObjectNode safe = JsonNodeFactory.instance.objectNode();
        for (String field : List.of("schemaVersion", "authority", "kind", "id", "businessCorrect"))
          if (original.has(field)) safe.set(field, businessValue(original.path(field)));
        ArrayNode paths = safe.putArray("changedFieldPaths");
        for (JsonNode path : original.path("changedFieldPaths"))
          if (path.isTextual() && path.asText().matches("^/(name|meaning|from|to|referenceDirection|businessDirection|connections/[0-9]+)$")) paths.add(path.asText());
        ArrayNode locations = safe.putArray("evidence");
        for (JsonNode location : original.path("evidence")) {
          ObjectNode safeLocation = locations.addObject();
          for (String field : List.of("schemaVersion", "verification", "sourceKey", "sourceTaskRef", "sourceBasisKey", "sourceRef", "blockRef", "sha256", "sourceStartOffsetUtf16", "lengthUtf16"))
            if (location.has(field)) safeLocation.set(field, businessValue(location.path(field)));
        }
        evidence.set(i, safe);
      }
      dataset.set("memberEvidence", evidence);
    }
    if (derived.path("sourceBasis").isObject())
      dataset.set("sourceBasis", businessValue(derived.path("sourceBasis")));
    dataset.set("graph", businessGraph(effective.path("overviewGraph"), dataset));
    appendRelationPresentation(dataset);
    return dataset;
  }

  private static final List<String> RELATION_FACETS = List.of(
      "business-handoff", "field-reference", "person-role", "action-result",
      "condition", "observation", "unclassified");

  private static String knownRelationFacet(String value) {
    return RELATION_FACETS.contains(value) ? value : "unclassified";
  }

  private static String relationColor(String facet) {
    return switch (facet) {
      case "business-handoff" -> "#176c5b";
      case "field-reference" -> "#7d9c9b";
      case "person-role" -> "#7261a8";
      case "action-result" -> "#b06632";
      case "condition" -> "#a25763";
      case "observation" -> "#b38a35";
      default -> "#6b7b88";
    };
  }

  private static void appendRelationPresentation(ObjectNode dataset) {
    ObjectNode presentation = dataset.putObject("relationPresentation");
    for (JsonNode relation : dataset.path("relations")) {
      String id = relation.path("key").asText(relation.path("id").asText());
      if (id.isBlank()) continue;
      ObjectNode row = presentation.putObject(id);
      row.put("facet", knownRelationFacet(relation.path("relationFacet").asText()));
      if (relation.path("operation").isTextual()) row.set("operation", relation.path("operation").deepCopy());
      ObjectNode reference = presentationDirection(relation, "referenceDirection",
          "referenceFrom", "referenceTo", false);
      ObjectNode business = presentationDirection(relation, "businessDirection",
          "flowFrom", "flowTo", false);
      if (!reference.isEmpty()) row.set("referenceDirection", reference);
      if (!business.isEmpty()) row.set("businessDirection", business);
    }
    ArrayNode styles = dataset.putArray("relationStyles");
    for (String facet : RELATION_FACETS) {
      String label = switch (facet) {
        case "business-handoff" -> "业务承接";
        case "field-reference" -> "字段引用";
        case "person-role" -> "人员与往来方";
        case "action-result" -> "动作与结果";
        case "condition" -> "审核与办理条件";
        case "observation" -> "观察与统计";
        default -> "未分类";
      };
      styles.addObject().put("key", facet).put("label", label)
          .put("color", relationColor(facet))
          .put("dashed", Set.of("field-reference", "observation").contains(facet))
          .put("width", "business-handoff".equals(facet) ? 2.4 : 1.5);
    }
  }

  private static ObjectNode presentationDirection(
      JsonNode relation, String nested, String flatFrom, String flatTo, boolean fallback) {
    JsonNode value = relation.path(nested);
    String from = presentationReference(value, "fromRef");
    String to = presentationReference(value, "toRef");
    if (from.isBlank()) from = presentationReference(value, "from");
    if (to.isBlank()) to = presentationReference(value, "to");
    if (from.isBlank() || to.isBlank()) {
      from = presentationReference(relation, flatFrom); to = presentationReference(relation, flatTo);
    }
    if (fallback && (from.isBlank() || to.isBlank())) {
      from = presentationReference(relation, "from"); to = presentationReference(relation, "to");
    }
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    if (!from.isBlank() && !to.isBlank()) result.put("fromRef", from).put("toRef", to);
    return result;
  }

  private static String presentationReference(JsonNode node, String field) {
    JsonNode value = node.path(field);
    return value.isTextual() ? value.textValue().strip() : "";
  }

  /** Summarizes existing decisions only; it cannot adopt or modify any business record. */
  private static void appendViewAdoptionStatus(
      ObjectNode dataset, ObjectNode derived, ObjectNode plan) {
    Map<String, String> recordIds = new LinkedHashMap<>();
    Set<String> ambiguousRecords = new LinkedHashSet<>();
    for (JsonNode member : derived.path("memberEvidence")) {
      if (!"CURRENT_HANDOFF_RECORD".equals(member.path("authority").asText())) continue;
      String key = member.path("originalRecord").path("key").asText();
      String id = member.path("id").asText();
      if (key.isBlank() || id.isBlank()) continue;
      if (recordIds.putIfAbsent(key, id) != null) ambiguousRecords.add(key);
    }
    Map<String, JsonNode> relations = new LinkedHashMap<>();
    for (JsonNode row : derived.path("effectiveCatalog").path("relations"))
      relations.put(row.path("key").asText(row.path("id").asText()), row);
    Map<String, List<JsonNode>> receipts = new LinkedHashMap<>();
    for (JsonNode row : derived.path("dispositions")) {
      if ("ADOPTION_DECISION".equals(row.path("kind").asText())
          && "VIEW_ADOPTION".equals(row.path("authority").asText()))
        receipts.computeIfAbsent(row.path("decisionId").asText(), ignored -> new ArrayList<>()).add(row);
    }
    Map<String, Integer> counts = new LinkedHashMap<>();
    for (JsonNode row : plan.path("decisions"))
      counts.merge(row.path("decisionId").asText(), 1, Integer::sum);
    ObjectNode summaries = dataset.putObject("viewAdoptionByRecord");
    for (JsonNode decision : plan.path("decisions")) {
      String target = decision.path("targetRecordRef").asText();
      String recordId = recordIds.get(target);
      if (recordId == null || ambiguousRecords.contains(target) || !relations.containsKey(recordId)) continue;
      String id = decision.path("decisionId").asText();
      String facet = decision.path("facet").asText();
      String slot = decision.path("slot").asText();
      if (!Set.of("ENDPOINT_DEFINITION", "CONTENT_PARENT", "RELATION_IDENTITY").contains(facet)
          || !("RELATION_IDENTITY".equals(facet) ? "RELATION".equals(slot)
              : Set.of("FROM", "TO").contains(slot))) continue;
      List<JsonNode> found = receipts.getOrDefault(id, List.of());
      String status = "UNAVAILABLE";
      if (counts.getOrDefault(id, 0) == 1 && found.size() == 1
          && target.equals(found.get(0).path("target").asText())) {
        String actual = found.get(0).path("status").asText();
        if (Set.of("DEFER", "REJECT").contains(actual)) status = actual;
        else if ("APPLY".equals(actual) && "APPLY".equals(decision.path("disposition").asText())
            && "ENDPOINT_DEFINITION".equals(facet)) {
          String ref = decision.path("targetDefinitionRef").asText();
          String expected = ref.startsWith("priorView/") ? ref.substring("priorView/".length()) : "";
          if (!expected.isBlank() && expected.equals(relations.get(recordId)
              .path("FROM".equals(slot) ? "from" : "to").asText())) status = "APPLY";
        }
      }
      ObjectNode summary = summaries.withArray(recordId).addObject();
      summary.put("facet", facet).put("slot", slot).put("status", status);
      if ("APPLY".equals(status)) summary.put("targetRef", relations.get(recordId)
          .path("FROM".equals(slot) ? "from" : "to").asText());
    }
  }

  private static void copyReviewedStatements(ObjectNode target, JsonNode source) {
    ArrayNode reviewed = target.putArray("latestReviewed");
    if (!source.isArray()) return;
    for (JsonNode value : source) {
      if (!(value instanceof ObjectNode statement)) continue;
      ObjectNode safe = reviewed.addObject();
      for (String field :
          List.of(
              "scopeKey",
              "scopeLabel",
              "recordRef",
              "relationLabel",
              "layer",
              "facet",
              "statement",
              "operationScope",
              "kind",
              "authority",
              "author")) {
        if (statement.path(field).isTextual()) {
          safe.set(
              field,
              "statement".equals(field)
                  ? statement.path(field).deepCopy()
                  : businessValue(statement.path(field)));
        }
      }
      ArrayNode refs = safe.putArray("sourceRefs");
      if (statement.path("sourceRefs").isArray()) {
        for (JsonNode ref : statement.path("sourceRefs")) {
          if (!(ref instanceof ObjectNode)) continue;
          ObjectNode safeRef = refs.addObject();
          for (String field : List.of("unitRef", "sourceRef", "symbol", "bodySha256")) {
            if (ref.path(field).isTextual()) safeRef.set(field, businessValue(ref.path(field)));
          }
        }
      }
    }
  }

  private static void copyBusinessArray(
      ObjectNode target, String field, JsonNode source, boolean requireRecordKind) {
    ArrayNode result = target.putArray(field);
    if (!source.isArray()) return;
    for (JsonNode value : source) {
      if (!(value instanceof ObjectNode object)) continue;
      if (requireRecordKind
          && !Set.of(
                  "objects",
                  "properties",
                  "links",
                  "relations",
                  "actions",
                  "rules",
                  "measures",
                  "metrics",
                  "dimensions",
                  "processes",
                  "effects")
              .contains(object.path("kind").asText())) continue;
      ObjectNode copy = (ObjectNode) businessValue(object);
      normalizeBusinessKey(copy);
      result.add(copy);
    }
  }

  private static void normalizeBusinessKey(ObjectNode record) {
    if (!record.hasNonNull("key") && record.path("id").isTextual())
      record.put("key", record.path("id").asText());
    if (!record.hasNonNull("id") && record.path("key").isTextual())
      record.put("id", record.path("key").asText());
  }

  private static JsonNode businessValue(JsonNode value) {
    if (value.isArray()) {
      ArrayNode result = JsonNodeFactory.instance.arrayNode();
      value.forEach(child -> result.add(businessValue(child)));
      return result;
    }
    if (value instanceof ObjectNode source) {
      ObjectNode result = JsonNodeFactory.instance.objectNode();
      source
          .fields()
          .forEachRemaining(
              entry -> {
                if (BUSINESS_FIELDS.contains(entry.getKey()))
                  result.set(entry.getKey(), businessValue(entry.getValue()));
                else if ("path".equals(entry.getKey())
                    && entry.getValue().isArray()
                    && (source.has("relationKey") || source.has("recordRef"))
                    && source.has("from")
                    && source.has("to")) {
                  result.set("path", businessValue(entry.getValue()));
                } else if (Set.of(
                            "nodeMappings",
                            "nodeRoles",
                            "nodeLabels",
                            "resourceRoles",
                            "contextGroups")
                        .contains(entry.getKey())
                    && entry.getValue().isObject()) {
                  ObjectNode map = result.putObject(entry.getKey());
                  entry
                      .getValue()
                      .fields()
                      .forEachRemaining(
                          item -> {
                            if (item.getValue().isTextual() || item.getValue().isArray())
                              map.set(item.getKey(), businessValue(item.getValue()));
                          });
                }
              });
      normalizeBusinessKey(result);
      return result;
    }
    if (value.isTextual()
        && (value.textValue().startsWith("/")
            || value.textValue().matches("^[A-Za-z]:[\\\\/].*"))) {
      return JsonNodeFactory.instance.nullNode();
    }
    return value.deepCopy();
  }

  private static ObjectNode businessGraph(JsonNode raw, ObjectNode dataset) {
    ObjectNode result =
        raw.isObject() ? (ObjectNode) businessValue(raw) : JsonNodeFactory.instance.objectNode();
    if (!result.path("nodes").isArray()) {
      Map<String, JsonNode> records = new LinkedHashMap<>();
      for (JsonNode record : dataset.path("effectiveCatalog").path("records"))
        records.put(record.path("key").asText(), record);
      for (JsonNode record : dataset.path("objects"))
        records.put(record.path("key").asText(), record);
      ArrayNode nodes = result.putArray("nodes");
      for (JsonNode ref : result.path("nodeRefs"))
        if (records.containsKey(ref.asText())) nodes.add(records.get(ref.asText()).deepCopy());
    }
    if (!result.path("edges").isArray()) result.putArray("edges");
    for (JsonNode edge : result.path("edges")) {
      if (edge instanceof ObjectNode object) {
        normalizeBusinessKey(object);
        if (!object.hasNonNull("relationKey") && object.path("recordRef").isTextual())
          object.set("relationKey", object.path("recordRef"));
      }
    }
    return result;
  }

  private String htmlProjected(ObjectNode view) {
    ObjectNode browserData = browserDataset(view);
    String data = jsonForScript(browserData);
    String svg = serverGraph(browserData);
    String provenance = visibleProvenance(browserData);
    return """
        <!doctype html>
        <html lang="zh-CN">
        <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>Refined ontology reading</title>
        <style>
        :root{color-scheme:light;font-family:system-ui,-apple-system,"Segoe UI",sans-serif}
        body{max-width:1240px;margin:0 auto;padding:1.25rem;line-height:1.5;color:#172033;background:#fff}
        h1,h2,h3{margin-bottom:.45rem}.muted{color:#5f6b7a}.summary{display:flex;gap:.75rem;flex-wrap:wrap}
        .summary span{background:#edf3fb;border-radius:.4rem;padding:.35rem .55rem}.tabs{display:flex;gap:.5rem;flex-wrap:wrap;margin:1rem 0}.toolbar{display:flex;gap:.5rem;align-items:center;flex-wrap:wrap}
        button{font:inherit;cursor:pointer;border:1px solid #7f8da0;border-radius:.35rem;background:#fff;padding:.35rem .6rem}
        button[aria-selected="true"]{background:#174ea6;color:#fff;border-color:#174ea6}.columns{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1.25fr);gap:1rem}
        .panel{border:1px solid #d7dde5;border-radius:.45rem;padding:.8rem;min-height:12rem}.list{display:grid;gap:.45rem}
        .item{display:block;width:100%;text-align:left;border-color:#d7dde5}.item small{display:block;color:#5f6b7a}.detail{display:grid;gap:.65rem}
        .detail h3{margin:.1rem 0}.detail-section{border-top:1px solid #e3e8ee;padding-top:.55rem}.detail-section h4{margin:0 0 .35rem;font-size:.95rem}.detail ul{margin:.2rem 0;padding-left:1.1rem}.detail dl{display:grid;grid-template-columns:minmax(7rem,auto) 1fr;gap:.25rem .6rem;margin:.25rem 0}.detail dt{font-weight:600}.detail dd{margin:0;overflow-wrap:anywhere}
        details{margin-top:1rem}.graph{border:1px solid #d7dde5;border-radius:.45rem;height:560px;overflow:hidden;background:#fbfcfe;touch-action:none}.graph svg{display:block;width:100%;height:560px;cursor:grab}.graph svg:active{cursor:grabbing}.graph g[role="button"]{cursor:pointer}.graph .edge path{pointer-events:stroke}.graph .node rect{filter:drop-shadow(0 1px 1px #bcc7d355)}.graph g[hidden]{display:none}.state{font-size:.9rem;color:#43536a}.admin-list{display:grid;gap:.55rem}.admin-item{border-left:3px solid #b9c6d8;padding-left:.55rem}.admin-item p{margin:.15rem 0}
        label{font-weight:600}select{font:inherit;padding:.25rem}
        @media(max-width:760px){.columns{grid-template-columns:1fr}}
        </style>
        </head>
        <body>
        <main>
        <h1>业务本体全景</h1>
        <p class="muted">只显示已投影的本体与关系。候选、采纳、来源审核和正式状态分别保留，不补造审批或业务结论。</p>
        <p class="muted">本页面仅作为阅读投影，不新增业务事实。</p>
        """
        + provenance
        + """
        <section aria-labelledby="overview-title"><h2 id="overview-title">全景</h2><div id="overview" class="summary"></div><p id="scope-wrap" hidden><label for="scope-selector">业务范围／焦点：</label><select id="scope-selector"></select></p></section>
        <section aria-labelledby="graph-title"><div class="toolbar"><h2 id="graph-title">本体关系</h2><button id="fit-graph" type="button">适配视图</button><button id="zoom-in" type="button">放大</button><button id="zoom-out" type="button">缩小</button></div><p class="muted">线条来自保存的 from/to；点击节点查看属性和明细，点击关系查看连接字段、约束、条件、动作和结果。</p><div id="graph" class="graph">"""
        + svg
        + """
        </div></section>
        <section aria-label="业务类别工作列表"><div id="tabs" class="tabs" role="tablist"></div><div class="columns"><section class="panel"><h2 id="list-title">工作列表</h2><div id="records" class="list"></div></section><section class="panel"><h2>阅读详情</h2><div id="detail" class="detail">请选择一个本体、关系或列表条目。</div></section></div></section>
        <details><summary>背景参考、来源与历史记录</summary><div id="administration" class="admin-list"></div></details>
        </main>
        <script id="refined-ontology-data" type="application/json">"""
        + data
        + """
        </script>
        <script>
        (() => {
          const view = JSON.parse(document.getElementById('refined-ontology-data').textContent);
          const byId = id => document.getElementById(id);
          const array = value => Array.isArray(value) ? value : [];
          const nonBlank = value => typeof value === 'string' && value.trim();
          const text = (value, fallback = '') => nonBlank(value) ? value : fallback;
          const labels = {documents:'类型',objects:'本体',properties:'属性',relations:'关系',actions:'动作',rules:'规则',measures:'数量',metrics:'指标',dimensions:'维度',processes:'过程',effects:'结果',attributes:'属性',detailLines:'所属明细',detailLineRefs:'明细',documentRef:'所属单据',warehouseRef:'仓库',sourceLineRef:'来源明细',quantityRef:'数量',productRef:'商品',key:'记录标识',name:'名称',title:'标题',label:'说明',meaning:'业务含义',identity:'标识',kind:'类型',valueType:'值类型',symbol:'符号',businessUnit:'业务单位',support:'支持依据',quote:'来源引文',sourceKey:'来源标识',source:'起点字段',target:'终点字段',sourceRefs:'出处',basisRefs:'出处',text:'说明',field:'字段',connectionFields:'连接字段',fieldConnections:'连接字段',fields:'字段',connections:'连接',constraints:'约束',conditions:'条件',rejectionConditions:'拒绝条件',businessRules:'业务规则',actionRefs:'动作引用',results:'结果',outcomes:'结果',originalPath:'原始路径',candidateState:'候选状态',adopted:'采纳状态',adoptionState:'采纳状态',sourceReviewState:'来源审核状态',sourceReviewed:'来源审核状态',formalState:'正式状态',businessMeaning:'业务含义',referenceDirection:'已保存的引用方向',businessDirection:'业务方向',filters:'筛选条件',boundaries:'业务边界',limitations:'限制',exceptions:'例外',formula:'计算公式',formulaLabel:'计算公式',expression:'表达式',operands:'计算输入',owners:'归属主体',when:'适用时点',stage:'阶段',result:'结果',actor:'参与角色',transitions:'过程衔接',targets:'作用对象',mechanism:'实现机制',mechanismBackground:'背景机制',code:'代码',description:'说明',problem:'问题'};
          const label = record => text(record && record.name, text(record && record.label, text(record && record.title, text(record && record.meaning, text(record && record.key, '未命名记录')))));
          const groups = [['documents','类型'],['objects','本体'],['properties','属性'],['relations','关系'],['actions','动作'],['rules','规则'],['measures','数量'],['metrics','指标'],['dimensions','维度'],['processes','过程'],['effects','结果']].filter(([key]) => array(view[key]).length);
          const backgroundRecords = () => Object.values((view.administration && view.administration.background) || {}).flatMap(array);
          const backgroundRelations = () => array(((view.administration && view.administration.background) || {}).relations);
          const allRecords = () => groups.flatMap(([key]) => array(view[key])).concat(array(view.documents).flatMap(record => array(record.detailLines)), backgroundRecords());
          const records = allRecords();
          const recordMap = new Map();
          records.filter(record => nonBlank(record.key)).forEach(record => { if (!recordMap.has(record.key)) recordMap.set(record.key, record); });
          const propertyMap = new Map();
          const ambiguousPropertyKeys = new Set();
          records.flatMap(record => array(record.properties)).filter(record => nonBlank(record.key) && !recordMap.has(record.key)).forEach(record => { if (propertyMap.has(record.key)) { propertyMap.delete(record.key); ambiguousPropertyKeys.add(record.key); } else if (!ambiguousPropertyKeys.has(record.key)) propertyMap.set(record.key, record); });
          const edgeMap = new Map(array(view.graph && view.graph.edges).filter(edge => nonBlank(edge.relationKey)).map(edge => [edge.relationKey, edge]));
          let activeGroup = groups[0] && groups[0][0];
          let scopeKeys = null;
          const reference = value => { const record = recordMap.get(value) || propertyMap.get(value); return record ? label(record) : String(value ?? ''); };
          const titleFor = key => labels[key] || key;
          const kindText = kind => ({DOCUMENT:'单据',DETAIL_LINE:'明细记录',ESTABLISHMENT:'建立关系',QUERY_FILTER:'查询筛选',ACTION_REJECTION:'动作拒绝'}[kind] || String(kind || ''));
          const section = (target, title) => { const box = document.createElement('section'); box.className = 'detail-section'; const heading = document.createElement('h4'); heading.textContent = title; box.append(heading); target.append(box); return box; };
          const valueInto = (target, value, field = '') => {
            if (value === null || value === undefined || value === '') return;
            if (field === 'sourceRefs' || field === 'basisRefs') { const details = document.createElement('details'); const summary = document.createElement('summary'); summary.textContent = '出处'; const body = document.createElement('div'); valueInto(body, value); details.append(summary, body); target.append(details); return; }
            if (Array.isArray(value)) { const list = document.createElement('ul'); value.forEach(item => { const row = document.createElement('li'); valueInto(row, item, field); list.append(row); }); target.append(list); return; }
            if (typeof value === 'object') { const detail = document.createElement('dl'); Object.entries(value).forEach(([key, item]) => { const fieldIdentifier = key === 'key' && ['fields','connectionFields','fieldConnections'].includes(field); if ((!fieldIdentifier && ['key','id','recordKey','facetId'].includes(key)) || item === null || item === undefined || item === '' || (Array.isArray(item) && !item.length)) return; const term = document.createElement('dt'); term.textContent = fieldIdentifier ? '字段标识' : titleFor(key); const definition = document.createElement('dd'); valueInto(definition, item, key); detail.append(term, definition); }); target.append(detail); return; }
            const line = document.createElement('span'); line.textContent = /(?:Ref|Refs|Key|Keys)$/.test(field) ? reference(value) : String(value); target.append(line);
          };
          const statesInto = (target, record) => { ['candidateState','adopted','adoptionState','sourceReviewState','sourceReviewed','formalState'].forEach(field => { if (record && record[field] !== undefined) { const box = section(target, titleFor(field)); valueInto(box, record[field], field); } }); };
          const ownDetailLines = key => array(view.documents).flatMap(document => array(document.detailLines).filter(line => line.documentRef === key || line.ownerRef === key || array(line.owners).includes(key)));
          const showNode = (key, revealDetail = false) => { const record = recordMap.get(key); const detail = byId('detail'); detail.replaceChildren(); if (!record) { detail.textContent = '未找到保存的本体记录。'; return; } const heading = document.createElement('h3'); heading.textContent = label(record); detail.append(heading); const kind = document.createElement('p'); kind.className = 'state'; kind.textContent = text(kindText(record.kind), '本体'); detail.append(kind); statesInto(detail, record); const skip = new Set(['key','id','name','label','title','kind','candidateState','adopted','adoptionState','sourceReviewState','sourceReviewed','formalState','state']); Object.entries(record).forEach(([field, value]) => { if (!skip.has(field) && value !== undefined && !(Array.isArray(value) && !value.length)) { const box = section(detail, titleFor(field)); valueInto(box, value, field); } }); const lines = ownDetailLines(key); if (lines.length && record.detailLines === undefined) { const box = section(detail, '所属单据明细'); valueInto(box, lines, 'detailLines'); } if (revealDetail) detail.scrollIntoView({block:'nearest'}); };
          const endpoint = (target, from, to) => { const line = document.createElement('p'); line.textContent = `关系方向：${reference(from)} → ${reference(to)}`; target.append(line); };
          const showEdge = (relationKey, revealDetail = false) => { const edge = edgeMap.get(relationKey); const relation = array(view.relations).concat(backgroundRelations()).find(record => record.key === relationKey); const detail = byId('detail'); detail.replaceChildren(); if (!relation) { detail.textContent = '未找到保存的关系记录。'; return; } const heading = document.createElement('h3'); heading.textContent = label(relation); detail.append(heading); if (edge) { const graphEndpoints = section(detail, '图中连接'); endpoint(graphEndpoints, edge.from, edge.to); } const savedFrom = relation.originalFrom || relation.from || (edge && (edge.originalFrom || edge.from)); const savedTo = relation.originalTo || relation.to || (edge && (edge.originalTo || edge.to)); if (savedFrom || savedTo) { const saved = section(detail, '关系记录方向'); endpoint(saved, savedFrom, savedTo); } if (relation.referenceDirection !== undefined || (edge && edge.referenceDirection !== undefined)) { const saved = section(detail, '已保存的引用方向说明'); valueInto(saved, relation.referenceDirection ?? (edge && edge.referenceDirection), 'referenceDirection'); } if (relation.businessDirection !== undefined || (edge && edge.businessDirection !== undefined)) { const direction = section(detail, '业务方向'); valueInto(direction, relation.businessDirection ?? (edge && edge.businessDirection), 'businessDirection'); } statesInto(detail, relation); const skip = new Set(['key','id','name','label','title','from','to','originalFrom','originalTo','lineRef','relationKey','role','candidateState','adopted','adoptionState','sourceReviewState','sourceReviewed','formalState','state','referenceDirection','businessDirection']); Object.entries(relation).forEach(([field, value]) => { if (!skip.has(field) && value !== undefined && !(Array.isArray(value) && !value.length)) { const box = section(detail, titleFor(field)); valueInto(box, value, field); } }); const corrections = array(view.memberEvidence).filter(item => item.authority === 'PROTECTED_CHANGE_EVIDENCE' && item.kind === 'relations' && item.id === relation.key); if (corrections.length) { const box = section(detail, '本次更正依据'); corrections.forEach(item => { valueInto(box, item.changedFieldPaths, 'changedFieldPaths'); valueInto(box, item.evidence, 'evidence'); }); } if (revealDetail) detail.scrollIntoView({block:'nearest'}); };
          const allowed = record => !scopeKeys || scopeKeys.has(record.key);
          const renderList = () => { const current = groups.find(([key]) => key === activeGroup); const list = byId('records'); list.replaceChildren(); byId('list-title').textContent = current ? current[1] : '工作列表'; if (!current) { list.textContent = '投影中没有可阅读的类别。'; return; } array(view[current[0]]).filter(allowed).forEach(record => { const button = document.createElement('button'); button.className = 'item'; button.type = 'button'; button.textContent = label(record); const state = document.createElement('small'); state.textContent = [kindText(record.kind),record.candidateState,record.adoptionState,record.sourceReviewState,record.formalState].filter(nonBlank).join(' · '); button.append(state); button.addEventListener('click', () => current[0] === 'relations' ? showEdge(record.key) : showNode(record.key)); list.append(button); }); if (!list.childElementCount) list.textContent = '当前显式范围没有此类记录。'; };
          const renderTabs = () => groups.forEach(([key, title]) => { const button = document.createElement('button'); button.type = 'button'; button.role = 'tab'; button.textContent = title; button.setAttribute('aria-selected', String(key === activeGroup)); button.addEventListener('click', () => { activeGroup = key; Array.from(byId('tabs').children).forEach(tab => tab.setAttribute('aria-selected', 'false')); button.setAttribute('aria-selected', 'true'); renderList(); }); byId('tabs').append(button); });
          const overview = [['类型',array(view.documents).length],['本体',array(view.objects).length],['关系',array(view.relations).length],['背景参考',backgroundRecords().length],['来源与历史记录',array(view.administration && view.administration.issues).length + array(view.administration && view.administration.isolated).length]];
          overview.forEach(([name, count]) => { const badge = document.createElement('span'); badge.textContent = `${name}：${count}`; byId('overview').append(badge); });
          const renderAdministration = () => { const target = byId('administration'); target.replaceChildren(); const administration = view.administration || {}; const background = administration.background || {}; Object.entries(background).forEach(([category, records]) => array(records).forEach(item => { const box = document.createElement('div'); box.className = 'admin-item'; const heading = document.createElement('strong'); heading.textContent = `背景参考／${titleFor(category)}`; const button = document.createElement('button'); button.className = 'item'; button.type = 'button'; button.textContent = label(item); button.addEventListener('click', () => category === 'relations' ? showEdge(item.key, true) : showNode(item.key, true)); box.append(heading, button); target.append(box); })); [['issues','问题'],['isolated','隔离记录'],['quarantined','隔离记录']].forEach(([key, title]) => array(administration[key]).forEach(item => { const box = document.createElement('div'); box.className = 'admin-item'; const heading = document.createElement('strong'); heading.textContent = `${title}／${text(item.category, text(item.assessment, '未分类'))}`; const message = document.createElement('p'); message.textContent = text(item.message, text(item.description, text(item.problem, text(item.explanation, text(item.reason, text(item.reasonCode, text(item.code, '保留供阅读'))))))); box.append(heading, message); const refs = item.refs || item.recordRefs || item.sourceRefs || item.statementRefs || item.evidenceRefs; if (refs) { const refLine = document.createElement('p'); refLine.textContent = `引用：${Array.isArray(refs) ? refs.map(reference).join('、') : reference(refs)}`; box.append(refLine); } target.append(box); })); if (!target.childElementCount) target.textContent = '没有需要展示的背景、来源或历史记录。'; };
          const svg = byId('ontology-graph');
          const baseBox = svg.getAttribute('viewBox').trim().split(/\s+/).map(Number);
          let box = baseBox.slice();
          const applyBox = () => svg.setAttribute('viewBox', box.join(' '));
          const zoom = factor => { const width = box[2] * factor; const height = box[3] * factor; if (width < 160 || width > 30000) return; box = [box[0] + (box[2] - width) / 2, box[1] + (box[3] - height) / 2, width, height]; applyBox(); };
          const svgGroupIsVisible = group => !group.hasAttribute('hidden') && getComputedStyle(group).display !== 'none';
          const fitVisibleNodes = () => { const nodes = Array.from(svg.querySelectorAll('g[data-node-key]')).filter(svgGroupIsVisible).map(node => { const local = node.getBBox(); const transform = node.transform.baseVal.consolidate(); return {x: local.x + (transform ? transform.matrix.e : 0), y: local.y + (transform ? transform.matrix.f : 0), width: local.width, height: local.height}; }); if (!nodes.length) { box = baseBox.slice(); applyBox(); return; } const left = Math.min(...nodes.map(node => node.x)); const top = Math.min(...nodes.map(node => node.y)); const right = Math.max(...nodes.map(node => node.x + node.width)); const bottom = Math.max(...nodes.map(node => node.y + node.height)); const padding = Math.max(40, Math.min(160, Math.max(right - left, bottom - top) * .12)); box = [left - padding, top - padding, Math.max(160, right - left + padding * 2), Math.max(120, bottom - top + padding * 2)]; applyBox(); };
          const layoutVisibleGraph = () => {
            const nodes = Array.from(svg.querySelectorAll('g[data-node-key]')).filter(svgGroupIsVisible);
            const columns = nodes.length <= 9 ? Math.max(1, Math.min(3, nodes.length)) : Math.max(3, Math.ceil(Math.sqrt(nodes.length)));
            const positions = new Map();
            nodes.forEach((node, index) => { const point = {x:125 + (index % columns) * 230, y:95 + Math.floor(index / columns) * 150}; positions.set(node.dataset.nodeKey, point); node.setAttribute('transform', `translate(${point.x} ${point.y})`); });
            const edgesByEndpoints = new Map();
            Array.from(svg.querySelectorAll('g[data-relation-key]')).filter(svgGroupIsVisible).forEach(edge => { const from = edge.dataset.from; const to = edge.dataset.to; if (!positions.has(from) || !positions.has(to)) return; const endpoints = JSON.stringify(from < to ? [from, to] : [to, from]); const group = edgesByEndpoints.get(endpoints) || []; group.push(edge); edgesByEndpoints.set(endpoints, group); });
            edgesByEndpoints.forEach(edges => edges.forEach((edge, index) => {
              const source = positions.get(edge.dataset.from); const target = positions.get(edge.dataset.to); const path = edge.querySelector('path'); const text = edge.querySelector('text'); if (!source || !target || !path || !text) return;
              if (edge.dataset.from === edge.dataset.to) { const side = index % 2 === 0 ? 1 : -1; const band = Math.floor(index / 2); const extent = 104 + band * 18; const rise = 42 + band * 12; path.setAttribute('d', `M ${source.x + side * 76} ${source.y - 18} C ${source.x + side * extent} ${source.y - rise} ${source.x + side * extent} ${source.y + rise} ${source.x + side * 76} ${source.y + 18}`); text.setAttribute('x', String(source.x + side * (extent + 4))); text.setAttribute('y', String(source.y - rise - 6)); return; }
              const first = edge.dataset.from < edge.dataset.to ? source : target; const second = edge.dataset.from < edge.dataset.to ? target : source; const length = Math.max(1, Math.hypot(second.x - first.x, second.y - first.y)); const lane = index - (edges.length - 1) / 2; const control = {x:(source.x + target.x) / 2 - (second.y - first.y) / length * lane * 26, y:(source.y + target.y) / 2 + (second.x - first.x) / length * lane * 26}; path.setAttribute('d', `M ${source.x} ${source.y} Q ${control.x} ${control.y} ${target.x} ${target.y}`); text.setAttribute('x', String((source.x + 2 * control.x + target.x) / 4)); text.setAttribute('y', String((source.y + 2 * control.y + target.y) / 4 - 7));
            }));
          };
          byId('fit-graph').addEventListener('click', fitVisibleNodes); byId('zoom-in').addEventListener('click', () => zoom(.8)); byId('zoom-out').addEventListener('click', () => zoom(1.25));
          let drag; svg.addEventListener('pointerdown', event => { if (event.target.closest('g[data-node-key],g[data-relation-key]')) return; drag = {x:event.clientX,y:event.clientY,box:box.slice()}; svg.setPointerCapture(event.pointerId); }); svg.addEventListener('pointermove', event => { if (!drag) return; const scale = drag.box[2] / Math.max(svg.clientWidth, 1); box = [drag.box[0] - (event.clientX - drag.x) * scale, drag.box[1] - (event.clientY - drag.y) * scale, drag.box[2], drag.box[3]]; applyBox(); }); svg.addEventListener('pointerup', () => { drag = null; }); svg.addEventListener('wheel', event => { if (!event.ctrlKey && !event.metaKey) return; event.preventDefault(); zoom(event.deltaY > 0 ? 1.12 : 1 / 1.12); }, {passive:false});
          const openGraphTarget = target => { const node = target.closest('g[data-node-key]'); const edge = target.closest('g[data-relation-key]'); if (node) showNode(node.dataset.nodeKey, true); else if (edge) showEdge(edge.dataset.relationKey, true); }; svg.addEventListener('click', event => openGraphTarget(event.target)); svg.addEventListener('keydown', event => { if ((event.key === 'Enter' || event.key === ' ') && event.target.matches('g[data-node-key],g[data-relation-key]')) { event.preventDefault(); openGraphTarget(event.target); } });
          const applyScope = () => { const edges = array(view.graph && view.graph.edges); const knownRelationKeys = new Set(array(view.relations).concat(backgroundRelations()).filter(relation => nonBlank(relation.key)).map(relation => relation.key)); const hasExplicitRelationSelection = scopeKeys && Array.from(scopeKeys).some(key => knownRelationKeys.has(key)); const explicitlySelectedRelationKeys = scopeKeys ? new Set(edges.filter(edge => scopeKeys.has(edge.relationKey)).map(edge => edge.relationKey)) : null; const selectedRelationKeys = scopeKeys ? (hasExplicitRelationSelection ? explicitlySelectedRelationKeys : new Set(edges.filter(edge => scopeKeys.has(edge.from) && scopeKeys.has(edge.to)).map(edge => edge.relationKey))) : null; const visibleNodeKeys = new Set(); if (scopeKeys) { array(view.graph && view.graph.nodes).filter(node => scopeKeys.has(node.key)).forEach(node => visibleNodeKeys.add(node.key)); edges.filter(edge => selectedRelationKeys.has(edge.relationKey)).forEach(edge => { visibleNodeKeys.add(edge.from); visibleNodeKeys.add(edge.to); }); } svg.querySelectorAll('g[data-node-key]').forEach(node => { node.toggleAttribute('hidden', !!scopeKeys && !visibleNodeKeys.has(node.dataset.nodeKey)); }); svg.querySelectorAll('g[data-relation-key]').forEach(edge => { edge.toggleAttribute('hidden', !!scopeKeys && !selectedRelationKeys.has(edge.dataset.relationKey)); }); layoutVisibleGraph(); renderList(); fitVisibleNodes(); };
          const scopeReferences = scope => ['recordKeys','objectRefs'].flatMap(field => array(scope[field])).filter(nonBlank);
          const scopes = array(view.scopes); if (scopes.length) { const select = byId('scope-selector'); const all = document.createElement('option'); all.value = ''; all.textContent = '全部已投影记录'; select.append(all); scopes.forEach((scope, index) => { const option = document.createElement('option'); option.value = String(index); option.textContent = label(scope); select.append(option); }); byId('scope-wrap').hidden = false; select.addEventListener('change', () => { const selected = select.value === '' ? null : scopes[Number(select.value)]; scopeKeys = selected ? new Set(scopeReferences(selected)) : null; applyScope(); }); }
          renderTabs(); applyScope(); renderAdministration();
        })();
        </script>
        </body>
        </html>
        """;
  }

  private static ObjectNode browserDataset(ObjectNode view) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    copyPublicProvenance(result, view);
    for (String category : BROWSER_CATEGORIES) {
      copyBusinessBrowserRecords(result, category, view.get(category), BROWSER_RECORD_FIELDS);
    }
    result.set("graph", browserGraph(view.get("graph")));
    ObjectNode administration = result.putObject("administration");
    ObjectNode background = administration.putObject("background");
    for (String category : BROWSER_CATEGORIES) {
      copyBackgroundBrowserRecords(background, category, view.get(category), BROWSER_RECORD_FIELDS);
    }
    for (String category : List.of("issues", "isolated", "quarantined")) {
      copyBrowserRecords(administration, category, view.get(category), BROWSER_ISSUE_FIELDS);
    }
    ArrayNode scopes = result.putArray("scopes");
    Set<String> emittedScopeKeys = new LinkedHashSet<>();
    copyBrowserScopes(scopes, view.path("projectionData").get("businessScopes"), emittedScopeKeys);
    copyBrowserScopes(scopes, view.get("businessScopes"), emittedScopeKeys);
    return result;
  }

  private static String visibleProvenance(ObjectNode browserData) {
    String schemaVersion = fieldText(browserData, "schemaVersion");
    ObjectNode sourceBasis =
        browserData.get("sourceBasis") instanceof ObjectNode value ? value : null;
    String sourceKind = sourceBasis == null ? "" : fieldText(sourceBasis, "kind");
    String snapshotId = sourceBasis == null ? "" : fieldText(sourceBasis, "snapshotId");
    String baseResult = browserData.path("baseResult").path("moduleReceiptId").asText("");

    StringBuilder out =
        new StringBuilder("<section class=\"provenance\" aria-label=\"目录依据\">")
            .append("<p>有效目录版本：")
            .append(html(schemaVersion))
            .append("</p>");
    if (nonBlank(sourceKind) && nonBlank(snapshotId)) {
      out.append("<p>来源依据：")
          .append(html(sourceKind))
          .append(" · 快照：")
          .append(html(snapshotId))
          .append("</p>");
    }
    if (nonBlank(baseResult)) {
      out.append("<p>基础目录结果：").append(html(baseResult)).append("</p>");
    }
    return out.append("</section>").toString();
  }

  private static void copyPublicProvenance(ObjectNode target, ObjectNode view) {
    target.put("schemaVersion", fieldText(view, "schemaVersion"));

    if (view.get("sourceBasis") instanceof ObjectNode sourceBasis) {
      String kind = fieldText(sourceBasis, "kind");
      String snapshotId = publicSnapshotId(sourceBasis.get("snapshotId"));
      if (nonBlank(kind) || nonBlank(snapshotId)) {
        ObjectNode publicSourceBasis = target.putObject("sourceBasis");
        if (nonBlank(kind)) {
          publicSourceBasis.put("kind", kind);
        }
        if (nonBlank(snapshotId)) {
          publicSourceBasis.put("snapshotId", snapshotId);
        }
      }
    }

    JsonNode receiptId =
        view.path("baseCheckpoint").path("catalogCheckpoint").path("moduleReceiptId").path("value");
    if (receiptId.isTextual() && nonBlank(receiptId.textValue())) {
      target.putObject("baseResult").put("moduleReceiptId", receiptId.textValue());
    }
  }

  private static String publicSnapshotId(JsonNode value) {
    if (value != null && value.isTextual()) {
      return value.textValue();
    }
    if (value instanceof ObjectNode metadata) {
      JsonNode typedValue = metadata.get("value");
      return typedValue != null && typedValue.isTextual() ? typedValue.textValue() : "";
    }
    return "";
  }

  private static void copyBrowserScopes(
      ArrayNode target, JsonNode source, Set<String> emittedScopeKeys) {
    if (!(source instanceof ArrayNode values)) return;
    for (JsonNode candidate : values) {
      if (!(candidate instanceof ObjectNode scope)) continue;
      String key = fieldText(scope, "key");
      if (!key.isBlank() && !emittedScopeKeys.add(key)) continue;
      target.add(browserRecord(scope, BROWSER_SCOPE_FIELDS));
    }
  }

  private static ObjectNode browserGraph(JsonNode source) {
    ObjectNode graph = JsonNodeFactory.instance.objectNode();
    ObjectNode raw = source instanceof ObjectNode value ? value : null;
    copyBrowserRecords(
        graph,
        "nodes",
        raw == null ? null : raw.get("nodes"),
        Set.of("key", "name", "label", "title", "meaning", "kind", "role"));
    copyBrowserRecords(
        graph,
        "edges",
        raw == null ? null : raw.get("edges"),
        Set.of(
            "relationKey",
            "from",
            "to",
            "role",
            "lineRef",
            "originalFrom",
            "originalTo",
            "businessDirection",
            "referenceDirection"));
    return graph;
  }

  private static void copyBrowserRecords(
      ObjectNode target, String field, JsonNode source, Set<String> allowedFields) {
    ArrayNode records = target.putArray(field);
    if (!(source instanceof ArrayNode values)) return;
    for (JsonNode candidate : values) {
      if (candidate instanceof ObjectNode record) records.add(browserRecord(record, allowedFields));
    }
  }

  private static void copyBusinessBrowserRecords(
      ObjectNode target, String field, JsonNode source, Set<String> allowedFields) {
    ArrayNode records = target.putArray(field);
    if (!(source instanceof ArrayNode values)) return;
    for (JsonNode candidate : values) {
      if (candidate instanceof ObjectNode record && !isMechanismBackground(record)) {
        records.add(browserRecord(record, allowedFields));
      }
    }
  }

  private static void copyBackgroundBrowserRecords(
      ObjectNode target, String field, JsonNode source, Set<String> allowedFields) {
    ArrayNode records = target.putArray(field);
    if (!(source instanceof ArrayNode values)) return;
    for (JsonNode candidate : values) {
      if (candidate instanceof ObjectNode record && isMechanismBackground(record)) {
        records.add(browserRecord(record, allowedFields));
      }
    }
  }

  private static boolean isMechanismBackground(ObjectNode record) {
    return record.path("mechanismBackground").isBoolean()
        && record.path("mechanismBackground").booleanValue();
  }

  private static ObjectNode browserRecord(ObjectNode source, Set<String> allowedFields) {
    ObjectNode target = JsonNodeFactory.instance.objectNode();
    for (String field : allowedFields) {
      JsonNode value = source.get(field);
      if (value != null && !value.isNull()) target.set(field, browserValue(value));
    }
    return target;
  }

  private static JsonNode browserValue(JsonNode value) {
    if (value.isValueNode()) return value.deepCopy();
    if (value instanceof ArrayNode values) {
      ArrayNode target = JsonNodeFactory.instance.arrayNode();
      for (JsonNode child : values) target.add(browserValue(child));
      return target;
    }
    if (value instanceof ObjectNode source) return browserRecord(source, BROWSER_RECORD_FIELDS);
    return JsonNodeFactory.instance.nullNode();
  }

  private static String serverGraph(ObjectNode data) {
    ObjectNode graph =
        data.path("graph") instanceof ObjectNode value
            ? value
            : JsonNodeFactory.instance.objectNode();
    List<ObjectNode> nodes = objectRecords(graph.get("nodes"));
    List<ObjectNode> edges = objectRecords(graph.get("edges"));
    Map<String, Integer> positions = new LinkedHashMap<>();
    int columns = Math.max(1, Math.min(4, nodes.size()));
    for (int index = 0; index < nodes.size(); index++) {
      String key = fieldText(nodes.get(index), "key");
      if (!key.isBlank()) positions.put(key, index);
    }
    Map<String, String> relationLabels = new LinkedHashMap<>();
    for (ObjectNode relation : objectRecords(data.get("relations"))) {
      String key = fieldText(relation, "key");
      if (!key.isBlank()) relationLabels.put(key, serverLabel(relation));
    }
    int rows = Math.max(1, (int) Math.ceil(nodes.size() / (double) columns));
    int width = Math.max(760, columns * 230 + 80);
    int height = Math.max(420, rows * 150 + 80);
    StringBuilder svg =
        new StringBuilder(
                "<svg id=\"ontology-graph\" xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ")
            .append(width)
            .append(' ')
            .append(height)
            .append("\" role=\"group\" aria-label=\"业务本体关系图\"><defs>");
    for (String facet : RELATION_FACETS)
      svg.append("<marker id=\"ontology-arrow-").append(facet)
          .append("\" viewBox=\"0 0 10 10\" refX=\"9\" refY=\"5\" markerWidth=\"7\" markerHeight=\"7\" orient=\"auto\"><path d=\"M 0 0 L 10 5 L 0 10 z\" fill=\"")
          .append(relationColor(facet)).append("\"/></marker>");
    svg.append("</defs>");
    for (ObjectNode edge : edges) {
      String relationKey = fieldText(edge, "relationKey");
      String from = fieldText(edge, "from");
      String to = fieldText(edge, "to");
      JsonNode presentation = data.path("relationPresentation").path(relationKey);
      String facet = knownRelationFacet(edge.path("relationFacet").asText(presentation.path("facet").asText()));
      if ("business-handoff".equals(facet)) {
        JsonNode flow = presentation.path("businessDirection");
        String flowFrom = edge.path("flowFrom").asText(flow.path("fromRef").asText());
        String flowTo = edge.path("flowTo").asText(flow.path("toRef").asText());
        if (positions.containsKey(flowFrom) && positions.containsKey(flowTo)) {
          from = flowFrom; to = flowTo;
        }
      }
      Integer source = positions.get(from);
      Integer target = positions.get(to);
      if (relationKey.isBlank() || source == null || target == null) continue;
      double sx = 125 + (source % columns) * 230.0;
      double sy = 95 + (source / columns) * 150.0;
      double tx = 125 + (target % columns) * 230.0;
      double ty = 95 + (target / columns) * 150.0;
      String path = "M " + sx + " " + sy + " L " + tx + " " + ty;
      String edgeLabel =
          nonBlank(fieldText(edge, "role"))
              ? fieldText(edge, "role")
              : relationLabels.getOrDefault(relationKey, "关系");
      String technicalDirection =
          serverName(nodes, from) + " → " + serverName(nodes, to)
              + ("business-handoff".equals(facet) ? "（业务推进方向）" : "（连线方向）");
      svg.append("<g class=\"edge\" data-relation-key=\"")
          .append(html(relationKey))
          .append("\" data-relation-facet=\"").append(facet)
          .append("\" data-from=\"")
          .append(html(from))
          .append("\" data-to=\"")
          .append(html(to))
          .append("\" role=\"button\" tabindex=\"0\" aria-label=\"")
          .append(html(technicalDirection))
          .append("\"><title>")
          .append(html(technicalDirection))
          .append("</title><path d=\"")
          .append(path)
          .append("\" fill=\"none\" stroke=\"").append(relationColor(facet))
          .append("\" stroke-width=\"").append("business-handoff".equals(facet) ? "2.4" : "1.5")
          .append("\"")
          .append(Set.of("field-reference", "observation").contains(facet) ? " stroke-dasharray=\"6 4\"" : "")
          .append(" marker-end=\"url(#ontology-arrow-").append(facet).append(")\"/><text x=\"")
          .append((sx + tx) / 2)
          .append("\" y=\"")
          .append((sy + ty) / 2 - 7)
          .append("\" text-anchor=\"middle\" font-size=\"12\" fill=\"#38556f\">")
          .append(html(edgeLabel))
          .append("</text></g>");
    }
    for (int index = 0; index < nodes.size(); index++) {
      ObjectNode node = nodes.get(index);
      String key = fieldText(node, "key");
      if (key.isBlank()) continue;
      double x = 125 + (index % columns) * 230.0;
      double y = 95 + (index / columns) * 150.0;
      String name = serverLabel(node);
      svg.append("<g class=\"node\" data-node-key=\"")
          .append(html(key))
          .append("\" role=\"button\" tabindex=\"0\" aria-label=\"")
          .append(html(name))
          .append("\" transform=\"translate(")
          .append(x)
          .append(' ')
          .append(y)
          .append(")\"><title>")
          .append(html(name))
          .append(
              "</title><rect x=\"-82\" y=\"-35\" width=\"164\" height=\"70\" rx=\"10\" fill=\"#f4faf8\" stroke=\"#5d9589\"/><text text-anchor=\"middle\" y=\"-4\" font-size=\"15\" fill=\"#184d47\">")
          .append(html(name))
          .append("</text><text text-anchor=\"middle\" y=\"18\" font-size=\"11\" fill=\"#54756f\">")
          .append(html(serverKindText(fieldText(node, "kind"))))
          .append("</text></g>");
    }
    return svg.append("</svg>").toString();
  }

  private static String serverKindText(String kind) {
    return switch (kind) {
      case "DOCUMENT" -> "单据";
      case "DETAIL_LINE" -> "明细记录";
      case "ESTABLISHMENT" -> "建立关系";
      case "QUERY_FILTER" -> "查询筛选";
      case "ACTION_REJECTION" -> "动作拒绝";
      default -> kind;
    };
  }

  private static List<ObjectNode> objectRecords(JsonNode value) {
    List<ObjectNode> records = new ArrayList<>();
    if (value instanceof ArrayNode values) {
      for (JsonNode candidate : values)
        if (candidate instanceof ObjectNode record) records.add(record);
    }
    return records;
  }

  private static String serverName(List<ObjectNode> nodes, String key) {
    for (ObjectNode node : nodes) if (key.equals(fieldText(node, "key"))) return serverLabel(node);
    return key;
  }

  private static String serverLabel(ObjectNode record) {
    for (String field : List.of("name", "label", "title", "meaning", "key")) {
      String value = fieldText(record, field);
      if (!value.isBlank()) return value;
    }
    return "未命名记录";
  }

  private static String fieldText(ObjectNode record, String field) {
    JsonNode value = record.get(field);
    return value != null && value.isTextual() ? value.textValue() : "";
  }

  private static boolean nonBlank(String value) {
    return value != null && !value.isBlank();
  }

  private static void refinedSection(StringBuilder out, String title, JsonNode... sources) {
    out.append("## ").append(title).append("\n\n");
    boolean found = false;
    for (JsonNode source : sources) {
      if (!(source instanceof ArrayNode records)) continue;
      for (JsonNode value : records) {
        if (!(value instanceof ObjectNode record)) continue;
        found = true;
        out.append("- ").append(refinedLabel(record)).append('\n');
        String meaning = record.path("meaning").asText();
        if (!meaning.isBlank()) out.append("  - ").append(meaning).append('\n');
        out.append("  - state: ")
            .append(record.path("candidateState").asText("UNSPECIFIED"))
            .append(" / ")
            .append(record.path("sourceReviewState").asText("UNSPECIFIED"))
            .append(" / ")
            .append(record.path("formalState").asText("UNSPECIFIED"))
            .append('\n');
      }
    }
    if (!found) out.append("- No records in this scoped category.\n");
    out.append('\n');
  }

  private static void appendJson(StringBuilder out, String label, JsonNode value) {
    out.append("### ").append(label).append("\n\n```json\n").append(value).append("\n```\n\n");
  }

  private static String refinedLabel(ObjectNode record) {
    for (String field : List.of("name", "meaning", "key")) {
      String value = record.path(field).asText();
      if (!value.isBlank()) return value;
    }
    return "Unnamed record";
  }

  private static String jsonForScript(ObjectNode value) {
    return value
        .toString()
        .replace("<", "\\u003c")
        .replace(">", "\\u003e")
        .replace("&", "\\u0026")
        .replace(String.valueOf((char) 0x2028), "\\u2028")
        .replace(String.valueOf((char) 0x2029), "\\u2029");
  }

  /**
   * Renders the one P10 accepted overlay. Candidate details remain visible, while graph nodes come
   * only from the accepted graph held by the supplied immutable view.
   */
  public String markdownUse(OntologyUseCatalogView view) {
    if (view == null) throw new IllegalArgumentException("ontology use catalog view is invalid");
    ObjectNode value = view.toJson();
    if (!OntologyUseCatalogConsumer.VIEW_SCHEMA.equals(value.path("schemaVersion").asText())) {
      throw new IllegalArgumentException("ontology use catalog view is invalid");
    }
    ObjectNode admission = object(value, "admission");
    ObjectNode candidateDetail = object(value, "candidateDetail");
    ObjectNode accepted = object(value, "acceptedGraph");
    StringBuilder out = new StringBuilder("# Ontology use catalog\n\n");
    out.append("Publication state: ")
        .append(value.path("publicationState").asText())
        .append("\nAdmission: ")
        .append(admission.path("state").asText())
        .append("\n\n");
    graphUse(
        out,
        "Entity, identity, property, and relation",
        object(accepted, "entityIdentityPropertyRelation"));
    graphUse(out, "Action, rule, and process", object(accepted, "actionRuleProcess"));
    graphUse(out, "Dimension, measure, and metric", object(accepted, "dimensionMeasureMetric"));
    out.append("## Candidate and review state\n\n")
        .append("- Candidates: ")
        .append(candidateDetail.path("candidateCount").asInt())
        .append("\n- Accepted: ")
        .append(candidateDetail.path("acceptedCount").asInt())
        .append("\n- Unknown or unreviewed: ")
        .append(candidateDetail.path("unknownCount").asInt())
        .append("\n- Conflicts: ")
        .append(candidateDetail.path("conflictCount").asInt())
        .append("\n- Quarantined: ")
        .append(candidateDetail.path("quarantineCount").asInt())
        .append("\n\n");
    out.append("## Details\n\n");
    JsonNode candidates = value.path("candidateRecords");
    if (candidates instanceof ArrayNode records) {
      for (JsonNode candidate : records) detailUse(out, candidate);
    }
    JsonNode revisions = value.path("revisions");
    if (revisions instanceof ArrayNode values && !values.isEmpty()) {
      out.append("## Revision proposals\n\n");
      for (JsonNode revision : values) {
        out.append("- ")
            .append(revision.path("suggestedAction").asText())
            .append(" [")
            .append(revision.path("decision").asText())
            .append("] ")
            .append(address(revision.path("targetPriorRef")))
            .append("\n");
      }
      out.append('\n');
    }
    return out.toString();
  }

  /**
   * Renders HTML from {@link #markdownUse(OntologyUseCatalogView)} without a second graph model.
   */
  public String htmlUse(OntologyUseCatalogView view) {
    String markdown = markdownUse(view);
    return "<!doctype html><html><head><meta charset=\"utf-8\"><title>Ontology use catalog</title>"
        + "<style>body{font-family:system-ui;margin:2rem}pre{white-space:pre-wrap}.mermaid{background:#fafafa;padding:1rem}</style>"
        + "</head><body><h1>Ontology use catalog</h1><pre>"
        + html(markdown)
        + "</pre></body></html>";
  }

  private static void graphUse(StringBuilder out, String title, ObjectNode graph) {
    out.append("## ").append(title).append("\n\n```mermaid\ngraph LR\n");
    Map<String, String> nodeIds = new LinkedHashMap<>();
    int number = 1;
    JsonNode rawNodes = graph.path("nodes");
    if (rawNodes instanceof ArrayNode nodes) {
      for (JsonNode node : nodes) {
        String id = "n" + number++;
        nodeIds.put(address(node.path("ref")), id);
        out.append(id)
            .append("(\"")
            .append(mermaid(node.path("label").asText(address(node.path("ref")))))
            .append("\")\n");
      }
    }
    JsonNode rawEdges = graph.path("edges");
    if (rawEdges instanceof ArrayNode edges) {
      for (JsonNode edge : edges) {
        String from = nodeIds.get(address(edge.path("from")));
        String to = nodeIds.get(address(edge.path("to")));
        if (from != null && to != null) {
          out.append(from)
              .append(" -->|\"")
              .append(mermaid(edge.path("kind").asText()))
              .append("\"| ")
              .append(to)
              .append("\n");
        }
      }
    }
    out.append("```\n\n");
  }

  private static void detailUse(StringBuilder out, JsonNode candidate) {
    out.append("- ")
        .append(candidate.path("category").asText())
        .append(" `")
        .append(address(candidate.path("ref")))
        .append("`: ")
        .append(label(candidate.path("record"), address(candidate.path("ref"))))
        .append(" [")
        .append(candidate.path("effectiveState").asText())
        .append("]\n")
        .append("  - response SHA-256: `")
        .append(candidate.path("responseFingerprint").asText())
        .append("`\n")
        .append("  - source map SHA-256: `")
        .append(candidate.path("sourceMapSha256").asText())
        .append("`\n");
    JsonNode evidence = candidate.path("record").path("evidence");
    if (evidence instanceof ArrayNode values && !values.isEmpty()) {
      JsonNode first = values.get(0);
      out.append("  - source: ").append(first.path("sourceRef").asText("unresolved source"));
      String quote = first.path("quote").asText();
      if (!quote.isBlank()) out.append(" — ").append(quote);
      out.append("\n");
    }
  }

  private static ObjectNode object(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException("ontology use catalog view is invalid");
    }
    return object;
  }

  private static String address(JsonNode reference) {
    if (!reference.isObject()) return "unknown-address";
    String task = reference.path("taskRef").asText();
    String category = reference.path("category").asText();
    String path = reference.path("path").asText();
    return task.isBlank() || category.isBlank() || path.isBlank()
        ? "unknown-address"
        : task + "/" + category + path;
  }

  private static String label(JsonNode record, String fallback) {
    for (String field : List.of("businessName", "businessQuestion", "meaning", "purpose")) {
      JsonNode value = record.get(field);
      if (value != null && value.isTextual() && !value.textValue().isBlank()) {
        return value.textValue();
      }
    }
    return fallback;
  }

  private static void section(
      StringBuilder out, String heading, List<Entry> entries, Set<String> categories) {
    out.append("## ").append(heading).append("\n\n```mermaid\ngraph LR\n");
    Map<String, String> nodeIds = new LinkedHashMap<>();
    int next = 1;
    for (Entry entry : entries)
      if (categories.contains(entry.category)) {
        String id = "n" + next++;
        nodeIds.put(entry.key(), id);
        out.append(id)
            .append("[\"")
            .append(mermaid(entry.label + " / " + entry.state))
            .append("\"]\n");
      }
    for (Entry entry : entries)
      if (categories.contains(entry.category)) {
        for (Reference ref : references(entry)) {
          String from = nodeIds.get(entry.key());
          String to = nodeIds.get(entry.taskRef + "\u001f" + ref.category + "\u001f" + ref.localId);
          if (from != null && to != null)
            out.append(from)
                .append(" -->|\"")
                .append(mermaid(ref.kind))
                .append("\"| ")
                .append(to)
                .append("\n");
        }
      }
    out.append("```\n\n");
  }

  private static List<Entry> entries(ObjectNode catalog) {
    if (catalog == null
        || !"ontology-catalog-v1".equals(catalog.path("schemaVersion").asText())
        || !"CANDIDATE_UNREVIEWED".equals(catalog.path("publicationState").asText())) {
      throw new IllegalArgumentException("ontology catalog is invalid");
    }
    List<Entry> result = new ArrayList<>();
    addDefinitions(result, catalog.path("records"));
    addAuxiliary(result, catalog.path("auxiliaryRecords"));
    result.sort(
        Comparator.comparing(Entry::category)
            .thenComparing(Entry::taskRef)
            .thenComparing(Entry::id));
    return List.copyOf(result);
  }

  private static void addDefinitions(List<Entry> into, JsonNode values) {
    if (!(values instanceof ArrayNode array)) return;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode row)
          || !active(row)
          || !(row.get("record") instanceof ObjectNode record)
          || !(row.path("taskScopedRef") instanceof ObjectNode scoped)) continue;
      add(
          into,
          scoped.path("taskRef").asText(),
          scoped.path("category").asText(),
          scoped.path("localId").asText(),
          record,
          row.path("effectiveState").asText());
    }
  }

  private static void addAuxiliary(List<Entry> into, JsonNode values) {
    if (!(values instanceof ArrayNode array)) return;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode row)
          || !active(row)
          || !(row.get("record") instanceof ObjectNode record)
          || !(row.path("taskScopedRef") instanceof ObjectNode scoped)) continue;
      add(
          into,
          scoped.path("taskRef").asText(),
          row.path("category").asText(),
          scoped.path("localId").asText(),
          record,
          row.path("effectiveState").asText());
    }
  }

  private static void add(
      List<Entry> into, String task, String category, String id, ObjectNode record, String state) {
    if (task.isBlank() || category.isBlank() || id.isBlank()) return;
    String label = text(record, "name", text(record, "condition", text(record, "question", id)));
    String semantic =
        record.path("semanticState").isTextual() ? record.path("semanticState").asText() : state;
    into.add(new Entry(task, category, id, label, semantic, record.deepCopy()));
  }

  private static boolean active(ObjectNode row) {
    String state = row.path("effectiveState").asText();
    return "ACTIVE".equals(state) && !"RETRACTED".equals(state) && !"QUARANTINED".equals(state);
  }

  private static List<Reference> references(Entry entry) {
    List<Reference> result = new ArrayList<>();
    ObjectNode value = entry.record;
    switch (entry.category) {
      case "relations" -> {
        one(result, value, "sourceObjectRef", "objectTypes");
        one(result, value, "targetObjectRef", "objectTypes");
      }
      case "properties" -> one(result, value, "ownerObjectRef", "objectTypes");
      case "identityCandidates" -> one(result, value, "objectRef", "objectTypes");
      case "processes" -> many(result, value, "actionRefs", "actions");
      case "actions" -> {
        many(result, value, "participantObjectRefs", "objectTypes");
        many(result, value, "ruleRefs", "rules");
      }
      case "rules" -> {
        many(result, value, "actionRefs", "actions");
        many(result, value, "objectRefs", "objectTypes");
      }
      case "metrics" -> {
        many(result, value, "measureRefs", "measures");
        many(result, value, "operandRefs", "measures");
        many(result, value, "dimensionRefs", "dimensions");
      }
      case "measures" -> many(result, value, "objectRefs", "objectTypes");
      case "dimensions" -> one(result, value, "observedObjectRef", "objectTypes");
      default -> {}
    }
    return result;
  }

  private static void one(List<Reference> into, ObjectNode value, String field, String category) {
    String ref = value.path(field).asText();
    if (!ref.isBlank()) into.add(new Reference(field, category, ref));
  }

  private static void many(List<Reference> into, ObjectNode value, String field, String category) {
    if (value.get(field) instanceof ArrayNode refs)
      for (JsonNode ref : refs) {
        if (ref.isTextual() && !ref.textValue().isBlank())
          into.add(new Reference(field, category, ref.textValue()));
      }
  }

  private static String text(ObjectNode value, String field, String fallback) {
    return value.path(field).isTextual() && !value.path(field).asText().isBlank()
        ? value.path(field).asText()
        : fallback;
  }

  private static String mermaid(String value) {
    return value
        .replace("\\", "\\\\")
        .replace("\"", "'")
        .replace("\n", " ")
        .replace("\r", " ")
        .replace("[", "(")
        .replace("]", ")")
        .replace("{", "(")
        .replace("}", ")")
        .replace(";", ",")
        .replace("<", "&lt;")
        .replace(">", "&gt;");
  }

  private static String html(String value) {
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }

  private record Entry(
      String taskRef, String category, String id, String label, String state, ObjectNode record) {
    String key() {
      return taskRef + "\u001f" + category + "\u001f" + id;
    }
  }

  private record Reference(String kind, String category, String localId) {}
}
