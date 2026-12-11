package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;

/** Ordinary display is a faithful mechanical view, not a semantic admission or old membership view. */
class OntologyReadingDrivenPresentationTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final List<String> CATEGORIES = List.of("objects", "identities", "properties", "relations", "actions",
      "rules", "processes", "dimensions", "measures", "metrics");

  @Test void exactApprovedOuterAndInnerStylesAndNavigationAreReused() throws Exception {
    String html = presentation("readingDrivenHtml", catalog());
    assertThat(html).contains("id=\"historical\"", "id=\"experiment-data\"",
        "data-panel=\"panorama\"", "data-panel=\"procurement\"", "data-panel=\"coverage\"", "data-panel=\"design\"");
    assertThat(styleSha(html)).isEqualTo("25ca8a367677883a62eee7514efeaa14962f62326adee2f195eaab168303f4ea");
    JsonNode payload = scriptJson(html, "experiment-data");
    String inner = new String(Base64.getDecoder().decode(payload.path("historicalHtmlBase64").asText()), StandardCharsets.UTF_8);
    assertThat(styleSha(inner)).isEqualTo("633f8c7542e3e6503644b66f4b06ccc010d2d0696a813404cbdd75dfdd4bea09");
    assertThat(inner).contains("id=\"share-data\"", "id=\"record-dialog\"");
    assertThat(html).doesNotContain("后续已核Luna原答（23条", "230条原关系保留", "395项是当前程序运行范围");
  }

  @Test void approvedTemplateCarriesExactNativePoolsWithoutAdoptingOpinions() throws Exception {
    ObjectNode catalog = catalog(), before = catalog.deepCopy();
    String html = presentation("readingDrivenHtml", catalog());
    JsonNode payload = scriptJson(html, "experiment-data");
    JsonNode data = payload.path("data");
    String inner = new String(Base64.getDecoder().decode(payload.path("historicalHtmlBase64").asText()), StandardCharsets.UTF_8);
    JsonNode innerData = scriptJson(inner, "share-data");
    for (JsonNode record : catalog.at("/derivedView/effectiveCatalog/records")) {
      assertThat(data.path("nativeRecords").path(record.path("id").asText())).isEqualTo(record);
      assertThat(innerData.path("nativeRecords").path(record.path("id").asText())).isEqualTo(record);
    }
    assertThat(data.path("nativeOpinions").path("record:objects"))
        .isEqualTo(catalog.at("/nativeReviewBinding/existingClaimReviews/0"));
    assertThat(innerData.path("nativeOpinions").path("record:objects"))
        .isEqualTo(catalog.at("/nativeReviewBinding/existingClaimReviews/0"));
    assertThat(catalog).isEqualTo(before);
  }

  private static JsonNode scriptJson(String html, String id) throws Exception {
    var matcher = Pattern.compile("<script id=\"" + id + "\"[^>]*>(.*?)</script>", Pattern.DOTALL).matcher(html);
    assertThat(matcher.find()).as("original data slot " + id).isTrue();
    return new ObjectMapper().readTree(matcher.group(1));
  }

  private static String styleSha(String html) throws Exception {
    var matcher = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL).matcher(html);
    assertThat(matcher.find()).isTrue();
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(matcher.group(1).getBytes(StandardCharsets.UTF_8)));
  }

  @Test void ordinaryExportsKeepAllCategoriesDetailsConditionsAndBothIndependentOpinions() throws Exception {
    ObjectNode catalog = catalog();
    ObjectNode before = catalog.deepCopy();
    String markdown = presentation("readingDrivenMarkdown", catalog);
    String html = presentation("readingDrivenHtml", catalog);
    for (String category : CATEGORIES) {
      assertThat(markdown).contains("model-" + category, "record:" + category);
      assertThat(html).contains("model-" + category, "record:" + category);
    }
    for (String value : List.of("odd formula with repeated operands", "save-only condition", "query-only condition",
        "FIRST_INDEPENDENT_REASON", "SECOND_INDEPENDENT_REASON", "read limitation", "check limitation", "NOT_APPLIED", "DISAGREED")) {
      assertThat(markdown).contains(value);
      assertThat(html).contains(value);
    }
    JsonNode data = scriptJson(html, "experiment-data").path("data");
    assertThat(data.path("referenceIndex").size()).isEqualTo(10);
    assertThat(data.path("nativeOpinions").path("record:objects").path("adoption").asText()).isEqualTo("NOT_APPLIED");
    assertThat(catalog).isEqualTo(before);
  }

  @Test void ordinaryHtmlEscapesModelTextWithoutChangingTheSavedJson() throws Exception {
    ObjectNode catalog = catalog();
    ((ObjectNode) catalog.at("/derivedView/effectiveCatalog/records/0"))
        .put("businessName", "<script>alert('model')</script>")
        .put("meaning", "<img src=x onerror=alert(1)> & quoted");
    ObjectNode before = catalog.deepCopy();
    String html = presentation("readingDrivenHtml", catalog);
    assertThat(html).contains("\\u003cscript\\u003e", "\\u003cimg", "\\u0026 quoted");
    assertThat(scriptJson(html, "experiment-data").at("/data/nativeRecords/record:objects/businessName").asText())
        .isEqualTo("<script>alert('model')</script>");
    assertThat(html).doesNotContain("<script>alert", "<img src=x");
    assertThat(catalog).isEqualTo(before);
  }

  @Test void onlySavedObjectEndpointsProduceEdgesAndRelatedReferencesNeverCreateOwnership() throws Exception {
    ObjectNode catalog = catalog();
    ObjectNode relation = (ObjectNode) catalog.at("/derivedView/effectiveCatalog/records/3");
    relation.put("fromRef", "record:objects").put("toRef", "record:objects");
    var records = (ArrayNode) catalog.at("/derivedView/effectiveCatalog/records");
    ObjectNode missing = relation.deepCopy().put("id", "relation:missing"); missing.remove("toRef");
    records.add(missing);
    records.add(relation.deepCopy().put("id", "relation:same-endpoints"));
    JsonNode data = scriptJson(presentation("readingDrivenHtml", catalog), "experiment-data").path("data");
    assertThat(data.path("relations").size()).isEqualTo(3);
    assertThat(data.at("/overviewGraph/edges").size()).isEqualTo(2);
    assertThat(data.at("/counts/unresolvedRelations").asInt()).isEqualTo(1);
    assertThat(data.path("presentation").isEmpty()).isTrue();
    assertThat(data.path("scenarios").isEmpty()).isTrue();
    assertThat(data.path("nativeRecords").path("relation:missing").has("owners")).isFalse();
    assertThat(data.at("/overviewGraph/coreNodeRefs").isEmpty()).isTrue();
  }

  @Test void incompleteHistoricalOpinionIsRetainedWithoutInventedAnswers() throws Exception {
    ObjectNode catalog = catalog();
    ObjectNode opinion = (ObjectNode) catalog.at("/nativeReviewBinding/existingClaimReviews/0");
    opinion.remove("reading"); opinion.remove("independentCheck"); opinion.put("readConclusion", "SUPPORTED");
    JsonNode retained = scriptJson(presentation("readingDrivenHtml", catalog), "experiment-data")
        .at("/data/nativeOpinions/record:objects");
    assertThat(retained).isEqualTo(opinion);
    assertThat(retained.has("reading")).isFalse();
    assertThat(retained.has("independentCheck")).isFalse();
  }

  @Test void ordinaryDisplayRequiresItsExactViewAndReadonlyContract() throws Exception {
    ObjectNode catalog = catalog();
    ((ObjectNode) catalog.path("nativeReviewBinding")).put("existingClaimReviewContract", "historical-other-contract");
    assertThatThrownBy(() -> presentation("readingDrivenHtml", catalog)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongView = catalog();
    ((ObjectNode) wrongView.path("derivedView")).put("schemaVersion", "ontology-issue-guided-business-view");
    assertThatThrownBy(() -> presentation("readingDrivenMarkdown", wrongView)).hasRootCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void artifactReaderRoutesOrdinaryOutputBeforeHistoricalMembershipProjection() throws Exception {
    Method method;
    try {
      method = OntologyArtifactReader.class.getDeclaredMethod("nativeReviewPresentation",
          ObjectNode.class, BusinessOutputArtifactKey.class, boolean.class);
    } catch (NoSuchMethodException absent) {
      throw new AssertionError("ordinary native artifacts need a display route before historical membership projection", absent);
    }
    method.setAccessible(true);
    ObjectNode catalog = catalog();
    String markdown = (String) method.invoke(null, catalog, BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN, true);
    String html = (String) method.invoke(null, catalog, BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, true);
    assertThat(markdown).isEqualTo(presentation("readingDrivenMarkdown", catalog));
    assertThat(html).isEqualTo(presentation("readingDrivenHtml", catalog));
    assertThat((String) method.invoke(null, catalog, BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML, true))
        .isEqualTo(html);
  }

  private static String presentation(String name, ObjectNode catalog) throws Exception {
    Method method;
    try { method = OntologyReviewedCompositionPresentation.class.getMethod(name, ObjectNode.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("ordinary records and independent opinions need " + name, absent); }
    return (String) method.invoke(null, catalog);
  }

  private static ObjectNode catalog() {
    ObjectNode catalog = N.objectNode();
    ObjectNode view = catalog.putObject("derivedView").put("schemaVersion", "ontology-native-first-reading-view")
        .put("projectionState", "CANDIDATE_UNREVIEWED");
    ObjectNode effective = view.putObject("effectiveCatalog");
    ArrayNode records = effective.putArray("records"), origins = view.putArray("origins");
    ObjectNode target = N.objectNode().put("taskRef", "ontology-use-local-source")
        .put("category", "entities").put("path", "/ontology/entities/0");
    for (String category : CATEGORIES) {
      ObjectNode record = records.addObject().put("id", "record:" + category).put("kind", category)
          .put("businessName", "model-" + category).put("meaning", "model meaning " + category);
      record.putArray("conditions").add("save-only condition").add("query-only condition");
      record.putArray("limitations").add("unknown meaning"); record.putArray("evidence");
      record.putArray("relatedRefs").add(target.deepCopy());
      record.putArray("details").addObject().put("name", "expression").put("value", "odd formula with repeated operands");
      effective.putArray(category).add(record.deepCopy());
      ObjectNode origin = origins.addObject().put("recordRef", "record:" + category);
      origin.set("nativeRef", category.equals("objects") ? target.deepCopy()
          : N.objectNode().put("taskRef", "ontology-use-local-source").put("category", category).put("path", "/ontology/" + category + "/0"));
    }
    ObjectNode binding = catalog.putObject("nativeReviewBinding")
        .put("existingClaimReviewContract", "ontology-reading-driven-claim-review");
    ObjectNode review = binding.putArray("existingClaimReviews").addObject()
        .put("questionRef", "question:one").put("pairState", "DISAGREED").put("adoption", "NOT_APPLIED");
    review.putArray("targetRefs").add("record:objects");
    review.putObject("reading").put("taskRef", "read-task").putObject("answer")
        .put("conclusion", "SUPPORTED").put("reason", "FIRST_INDEPENDENT_REASON").putArray("limitations").add("read limitation");
    review.putObject("independentCheck").put("taskRef", "check-task").putObject("answer")
        .put("conclusion", "CONTRADICTED").put("reason", "SECOND_INDEPENDENT_REASON").putArray("limitations").add("check limitation");
    return catalog;
  }

  private static String anchor(String ref) {
    return "record-" + Base64.getUrlEncoder().withoutPadding().encodeToString(ref.getBytes(StandardCharsets.UTF_8));
  }
}
