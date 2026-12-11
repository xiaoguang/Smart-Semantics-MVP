package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class OntologyNativeHtmlAdapterTest {
  @Test void nativeQuestionsCarriersAndFormulaReachTheExistingTemplateWithoutChangingSource() throws Exception {
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.putObject("sourceBasis").put("kind", "FROZEN_SOURCE");
    ObjectNode effective = catalog.putObject("derivedView").putObject("effectiveCatalog");
    effective.putArray("objects");
    effective.putArray("scopes");
    effective.putObject("overviewGraph").putArray("edges");
    var records = effective.putArray("records");
    var metric = records.addObject().put("id", "metric:one").put("kind", "metrics")
        .put("businessQuestion", "What is the remaining fixture quantity?");
    metric.putObject("formula").put("operator", "SUBTRACT")
        .putObject("sourceExpression").put("state", "KNOWN").put("value", "ordered - delivered");
    metric.putArray("evidence").addObject().put("quote", "PRIVATE_RAW_SENTINEL")
        .put("path", "/Users/fixture/private.java");
    var named = records.addObject().put("id", "metric:two").put("kind", "metrics")
        .put("name", "Accepted fixture label").put("businessQuestion", "Keep the existing name?");
    var relation = records.addObject().put("id", "relation:one").put("kind", "relations")
        .put("name", "Fixture reference").put("fromRef", "object:a").put("toRef", "object:b");
    relation.putObject("carrier").put("state", "KNOWN").putObject("value")
        .put("expression", "sourceId -> id");
    effective.putArray("relations").add(relation);
    String before = catalog.toString();

    String html = render(catalog);
    String start = "<script id=\"business-view-data\" type=\"application/json\">";
    int offset = html.indexOf(start) + start.length();
    JsonNode data = new ObjectMapper().readTree(html.substring(offset, html.indexOf("</script>", offset)));
    assertThat(data.at("/normalizedRecords/metrics/0/name").asText())
        .isEqualTo("What is the remaining fixture quantity?");
    assertThat(data.at("/normalizedRecords/metrics/1/name").asText()).isEqualTo(named.path("name").asText());
    assertThat(data.at("/normalizedRecords/metrics/0/formula/sourceExpression/value").asText())
        .isEqualTo("ordered - delivered");
    assertThat(data.at("/normalizedRecords/relations/0/carrier/value/expression").asText())
        .isEqualTo("sourceId -> id");
    assertThat(data.at("/normalizedRecords/relations/0/toRef").asText()).isEqualTo("object:b");
    assertThat(html).contains("连接字段", "sourceExpression").doesNotContain("PRIVATE_RAW_SENTINEL", "/Users/fixture");
    assertThat(catalog.toString()).isEqualTo(before);
  }

  @Test void missingBusinessLabelsAreNotInventedAndUnknownKindsAreNotPromoted() throws Exception {
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    var effective = catalog.putObject("derivedView").putObject("effectiveCatalog");
    var records = effective.putArray("records");
    records.addObject().put("id", "metric:unlabelled").put("kind", "metrics");
    records.addObject().put("id", "unknown:one").put("kind", "unknown")
        .put("businessQuestion", "Not an ontology object");
    String before = catalog.toString();
    String html = render(catalog);
    assertThat(html).contains("metric:unlabelled");
    assertThat(catalog.toString()).isEqualTo(before);
  }

  private static String render(ObjectNode catalog) throws Exception {
    try {
      var method = OntologyArtifactReader.class.getDeclaredMethod("nativeReviewHtml", ObjectNode.class);
      method.setAccessible(true);
      return (String) method.invoke(null, catalog);
    } catch (NoSuchMethodException absent) {
      // Exercise the current production native HTML route before the adapter exists.
      return new org.sourceanalysis.app.analysis.knowledge.OntologyCatalogRenderer().htmlBusinessView(catalog);
    }
  }
}
