package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Adds the separately versioned readiness audit to an unchanged historical business view. */
public final class OntologyBusinessReadinessPresentation {
  private OntologyBusinessReadinessPresentation() {}

  public static String append(String html, ObjectNode view) {
    return append(html, view, null, null, null, null);
  }

  public static String append(String html, ObjectNode view, Map<String, ? extends Number> reads,
      Map<String, ? extends Number> materialization, String sourceReadState, String verification) {
    JsonNode report = view.path("semanticCorrespondenceResolution");
    JsonNode audit = view.path("businessReadinessAssessment");
    if (!"ontology-semantic-correspondence-resolution-v7".equals(report.path("schemaVersion").asText())
        || !"ontology-business-readiness-assessment-v1".equals(audit.path("schemaVersion").asText())
        || !report.path("schemaVersion").equals(audit.path("sourceSemanticReportVersion")))
      throw new IllegalArgumentException("business readiness presentation version invalid");
    String marker = "</body>";
    int position = html.indexOf(marker);
    if (position < 0 || position != html.lastIndexOf(marker))
      throw new IllegalArgumentException("business readiness HTML boundary invalid");
    Map<String, String> names = new LinkedHashMap<>();
    for (String category : List.of("records", "relations", "objects")) {
      for (JsonNode record : view.path("effectiveCatalog").path(category)) {
        String id = record.path("id").asText(record.path("key").asText());
        String name = record.path("name").asText();
        if (!id.isBlank() && !name.isBlank()) names.putIfAbsent(id, name);
      }
    }
    StringBuilder section = new StringBuilder("<details class=\"card\" id=\"business-readiness-assessment\"><summary>业务就绪评估</summary><p>原语义报告：")
        .append(escape(report.path("schemaVersion").asText()))
        .append("；本次分项评估：").append(escape(audit.path("schemaVersion").asText()))
        .append("。未评估表示尚未完成该项判断，不表示没有资料或效果。</p>");
    for (String field : List.of("typeScopeAssessments", "quantityComparability", "effectConditions")) {
      JsonNode rows = audit.path(field);
      if (!rows.isArray()) throw new IllegalArgumentException("business readiness assessment rows invalid");
      section.append("<h3>").append(switch (field) {
        case "typeScopeAssessments" -> "类型与适用范围";
        case "quantityComparability" -> "计量口径与可比性";
        default -> "操作与业务效果";
      }).append("</h3>");
      if (rows.isEmpty()) { section.append("<p>无已登记项</p>"); continue; }
      section.append("<ul>");
      for (JsonNode row : rows) {
        String ref = row.path("recordRef").asText();
        section.append("<li><strong>").append(escape(names.getOrDefault(ref, ref.isBlank() ? "未指定记录" : ref)))
            .append("</strong>");
        if (!ref.isBlank() && names.containsKey(ref)) section.append("（").append(escape(ref)).append("）");
        for (String key : List.of("operation", "state", "sourceAvailability", "sourceReadState",
            "evidenceScope", "reviewState", "adoptionState", "persistenceAssessment", "reversalAssessment", "algorithmAssessment")) {
          if (row.path(key).isTextual()) section.append("；").append(label(key)).append("：")
              .append(escape(explain(row.path(key).asText())));
        }
        section.append("</li>");
      }
      section.append("</ul>");
    }
    if (reads != null && materialization != null) {
      section.append("<p id=\"business-readiness-verification\"");
      appendMetric(section, "handoff-reads", reads.get("handoff"));
      appendMetric(section, "current-view-reads", reads.get("currentView"));
      appendMetric(section, "denied-reads", reads.get("denied"));
      for (String field : List.of("metadataBytes", "largeTreesSkipped", "sourceRawTreesMaterialized", "verifiedPayloadBytes", "capturedPayloadBytes")) {
        String attribute = switch (field) {
          case "metadataBytes" -> "metadata-bytes"; case "largeTreesSkipped" -> "large-trees-skipped";
          case "sourceRawTreesMaterialized" -> "source-raw-trees-materialized";
          case "verifiedPayloadBytes" -> "verified-payload-bytes"; default -> "captured-payload-bytes";
        };
        appendMetric(section, attribute, materialization.get(field));
      }
      section.append(">输入校验：").append(escape(verification == null ? "" : verification))
          .append("；源码读取：").append(escape(explain(sourceReadState == null ? "" : sourceReadState)))
          .append("。</p>");
    }
    section.append("</details>");
    return html.substring(0, position) + section + html.substring(position);
  }

  private static void appendMetric(StringBuilder target, String name, Number value) {
    if (value == null) return;
    long count = value.longValue();
    if (count < 0) throw new IllegalArgumentException("business readiness metric invalid");
    target.append(" data-").append(name).append("=\"").append(count).append("\"");
  }

  private static String label(String field) {
    return switch (field) {
      case "operation" -> "操作"; case "state" -> "状态"; case "sourceAvailability" -> "来源";
      case "sourceReadState" -> "源码读取"; case "evidenceScope" -> "证据范围";
      case "reviewState" -> "审阅"; case "adoptionState" -> "采纳"; case "persistenceAssessment" -> "保存效果";
      case "reversalAssessment" -> "反向效果"; default -> "算法";
    };
  }

  private static String explain(String value) {
    return switch (value) {
      case "NOT_EVALUATED" -> "未评估"; case "REVIEW_REQUIRED" -> "待审阅";
      case "NOT_APPLICABLE" -> "不适用"; case "UNPROVEN" -> "未证明";
      case "PROVEN" -> "已证明"; case "AVAILABLE" -> "资料可用";
      case "PERSISTED_RESULT_AVAILABLE" -> "已保存结果可用"; case "NOT_SELECTED" -> "未读取源码";
      case "SAVED_SEMANTIC_RESULT" -> "已保存的语义结果"; case "NOT_ADOPTED" -> "未采纳";
      case "REVIEWED_FACET_AVAILABLE" -> "已有审阅面向";
      default -> value;
    };
  }

  private static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&#39;");
  }
}
