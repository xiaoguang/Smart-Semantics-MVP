package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class OntologyScopedRelationPresentationTest {
  @Test void semanticHistoryRecipeKeepsTheMigrationNoticeAndInheritedDispositionLabels() {
    var f = OntologyScopedRelationAdoptionTest.fixture();
    var catalog = OntologyReviewedCompositionTest.N.objectNode();
    catalog.set("derivedView", OntologyScopedRelationAdoptionTest.project(f));
    catalog.put("recipeVersion", "adopted-citation-history-migration");
    assertThat(OntologyReviewedCompositionPresentation.scopedHtml(catalog))
        .contains("<p id=\"evidence-history-migration\">", "本次未启动模型");
    catalog.put("recipeVersion", "reviewed-live-citation-replacement");
    assertThat(OntologyReviewedCompositionPresentation.scopedHtml(catalog))
        .doesNotContain("<p id=\"evidence-history-migration\">");
  }

  @Test void sharedCitationFormatRejectsAnUnrelatedOrMixedExecutionOwner() throws Exception {
    var contract = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract");
    var recipe = contract.getMethod("recipeForPublicationOwner", String.class, String.class);
    assertThat(recipe.invoke(null, "ontology-citation-lifecycle",
        "ontology-execution-adopted-citation-history-migration"))
        .isEqualTo("adopted-citation-history-migration");
    assertThat(recipe.invoke(null, "v32", "model-job-execution-config-v37"))
        .isEqualTo("reviewed-live-citation-replacement");
    for (String[] invalid : new String[][] {
        {"v32", "ontology-execution-adopted-citation-history-migration"},
        {"ontology-citation-lifecycle", "model-job-execution-config-v37"},
        {"ontology-citation-lifecycle", "ontology-execution-unknown"},
        {"v31", "model-job-execution-config-v39"}}) {
      org.assertj.core.api.Assertions.assertThatThrownBy(
          () -> recipe.invoke(null, invalid[0], invalid[1]))
          .isInstanceOf(java.lang.reflect.InvocationTargetException.class)
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void semanticCitationContractSeparatesFormatAndRecipe() throws Exception {
    var contract = Class.forName(
        "org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract");
    var schema = contract.getMethod("schema", String.class);
    assertThat(schema.invoke(null, "catalog")).isEqualTo("ontology-catalog-with-citation-lifecycle");
    assertThat(schema.invoke(null, "source-map")).isEqualTo("ontology-source-map-with-citation-lifecycle");
    var recipe = contract.getMethod("recipe", boolean.class);
    assertThat(recipe.invoke(null, true)).isEqualTo("adopted-citation-history-migration");
    assertThat(recipe.invoke(null, false)).isEqualTo("reviewed-live-citation-replacement");
  }


  @Test void citationLifecycleNamesDistinguishPublicationContractAndDisplayIndex() throws Exception {
    var verified = OntologyReviewedComposition.VerifiedScopedRelations.class;
    assertThat(verified.getMethod("usesCitationLifecyclePublicationContract").getReturnType())
        .isEqualTo(boolean.class);
    assertThat(verified.getMethod("v5Documents").getReturnType()).isEqualTo(boolean.class);

    var hasIndex = OntologyReviewedCompositionPresentation.class
        .getDeclaredMethod("hasCitationLifecycleIndex", ObjectNode.class);
    hasIndex.setAccessible(true);
    var layer = OntologyReviewedCompositionTest.N.objectNode();
    layer.put("schemaVersion", OntologyReviewedComposition.SCOPED_LIVE_FULL_VIEW_VERSION);
    assertThat(hasIndex.invoke(null, layer)).isEqualTo(false);
    layer.put("schemaVersion", OntologyReviewedComposition.SCOPED_LIVE_V3_VIEW_VERSION);
    assertThat(hasIndex.invoke(null, layer)).isEqualTo(true);
  }

  @Test void fullLiveViewPublishesAnEmptyUnresolvedQuestionAcrossAllOutputs() {
    var f=OntologyScopedRelationAdoptionTest.fixture();var view=OntologyScopedRelationAdoptionTest.project(f);
    ObjectNode layer=(ObjectNode)view.path("scopedRelations");layer.put("schemaVersion","ontology-scoped-relation-view-v4");
    layer.putArray("liveReadings");layer.putArray("liveAmendments");layer.putArray("liveCandidates");
    ObjectNode question=layer.putArray("liveQuestionDispositions").addObject().put("questionRef","question:missing-source").put("outcome","UNRESOLVED").put("status","UNRESOLVED");
    question.putArray("acceptedItemRefs");question.putArray("isolatedAtomRefs");question.putArray("unsupportedAtomRefs");question.putArray("reasons");
    question.putArray("missingSources").add("Specific operation source is missing");
    question.putArray("unansweredRequirements").addObject().put("originalFragment","operation result").put("explanation","Source not supplied");
    ObjectNode catalog=OntologyReviewedCompositionTest.N.objectNode();catalog.set("derivedView",view);
    assertThat(OntologyReviewedCompositionPresentation.scopedReading(catalog).at("/scopedRelations/liveQuestionDispositions/0")).isEqualTo(question);
    assertThat(OntologyReviewedCompositionPresentation.scopedMarkdown(catalog)).contains("question:missing-source","Specific operation source is missing");
    assertThat(OntologyReviewedCompositionPresentation.scopedHtml(catalog)).contains("live-question-status","question:missing-source");
  }
  @Test void nativeLiveViewKeepsAtomicDetailsAndAddressesItsAdoptedField() {
    var f=OntologyScopedRelationAdoptionTest.fixture(); var view=OntologyScopedRelationAdoptionTest.project(f);
    ObjectNode layer=(ObjectNode)view.path("scopedRelations");
    layer.put("schemaVersion","ontology-scoped-relation-view-v3");
    ObjectNode amendment=layer.putArray("liveAmendments").addObject().put("atomRef","atom:synthetic")
        .put("recordRef","entry").put("field","meaning").put("before","Before").put("after","Supported meaning");
    amendment.putArray("sourcePositions"); layer.putArray("liveReadings"); layer.putArray("liveCandidates");
    ObjectNode catalog=OntologyReviewedCompositionTest.N.objectNode(); catalog.set("derivedView",view);
    var reading=OntologyReviewedCompositionPresentation.scopedReading(catalog);
    assertThat(reading.path("itemIndex").has("live:atom:synthetic")).isTrue();
    assertThat(OntologyReviewedCompositionPresentation.scopedMarkdown(catalog)).contains("Supported meaning");
    assertThat(OntologyReviewedCompositionPresentation.scopedHtml(catalog)).contains("data-live-amendment", "Supported meaning", "boundaryDecisions");
    assertThat(view.path("effectiveCatalog")).isEqualTo(f.view().path("effectiveCatalog"));
  }
  @Test void adoptedFacetTextAndTwoBoundaryDecisionsAgreeAcrossOutputs(){
    var f=OntologyScopedRelationAdoptionTest.fixture();var view=OntologyScopedRelationAdoptionTest.project(f);
    var layer=(ObjectNode)view.path("scopedRelations");layer.put("schemaVersion","ontology-scoped-relation-view-v2");
    var facet=layer.putArray("facets").addObject().put("itemRef","atomic-reviewed:one").put("kind","RELATION_FACET").put("facet","actions")
        .put("fromRef","entry").put("toRef","session").put("scopeRef","save only").put("disposition","ADOPTED").put("sourceCheck","VERIFIED").put("semanticReview","ACCEPTED");
    facet.putObject("originalClaim").put("text","保存本条记录的会话关联");facet.putArray("sourcePositions");
    var boundaries=layer.putArray("boundaryDecisions");for(String id:new String[]{"entry","session"}){
      var b=boundaries.addObject().put("itemRef","boundary:"+id).put("kind","OBJECT_BOUNDARY").put("objectRef",id).put("text","限定材料的独立身份")
          .put("scope","provided code").put("disposition","ADOPTED");b.putObject("originalClaim").put("text","限定材料的独立身份");
    }
    layer.putArray("explanationSupplements");var c=OntologyReviewedCompositionTest.N.objectNode();c.set("derivedView",view);
    var reading=OntologyReviewedCompositionPresentation.scopedReading(c);for(String id:new String[]{"atomic-reviewed:one","boundary:entry","boundary:session"})assertThat(reading.path("itemIndex").has(id)).isTrue();
    assertThat(OntologyReviewedCompositionPresentation.scopedMarkdown(c)).contains("保存本条记录的会话关联","boundary:entry","boundary:session");
    String html=OntologyReviewedCompositionPresentation.scopedHtml(c);assertThat(html).contains("保存本条记录的会话关联","boundaryDecisions","explanationSupplements");
    assertThat(html).doesNotContain("新增连接、约束、条件、动作和结果尚无本次采用");
    assertThat(view.path("effectiveCatalog")).isEqualTo(f.view().path("effectiveCatalog"));
  }

  @Test void rendererDoesNotCallAnExplicitPartWholeAnOrdinaryAssociation() {
    var f=OntologyScopedRelationAdoptionTest.fixture();var view=OntologyScopedRelationAdoptionTest.project(f);
    ((ObjectNode)view.at("/scopedRelations/adoptedItems/0")).put("kind","PART_WHOLE");
    var catalog=OntologyReviewedCompositionTest.N.objectNode();catalog.set("derivedView",view);
    assertThat(OntologyReviewedCompositionPresentation.scopedMarkdown(catalog)).contains("entry → session");
  }
  @Test void richCandidatesAreAddressableWithoutPresentingThemAsAdoptedBusinessFacts() {
    var f=OntologyScopedRelationAdoptionTest.fixture(); var input=OntologyScopedRelationFacetTest.fullInput(f);
    input.withArray("savedReadings").add(OntologyScopedRelationFacetTest.savedReading());
    var catalog=OntologyReviewedCompositionTest.N.objectNode(); catalog.set("derivedView",OntologyScopedRelationFacetTest.fullProject(f.view(),input,f));
    var data=OntologyReviewedCompositionPresentation.scopedReading(catalog);
    String ref=data.at("/scopedRelations/facets/0/itemRef").asText();
    assertThat(data.path("itemIndex").has(ref)).isTrue();
    assertThat(data.at("/itemIndex/"+ref+"/disposition").asText()).isEqualTo("CANDIDATE");
    assertThat(OntologyReviewedCompositionPresentation.scopedHtml(catalog)).contains("候选分项", "qualifiedFacets");
    assertThat(OntologyReviewedCompositionPresentation.scopedMarkdown(catalog)).contains(ref);
  }
  @Test void jsonMarkdownHtmlExposeTheSameAdoptedItemWithoutChangingOriginalGraph() throws Exception {
    var f = OntologyScopedRelationAdoptionTest.fixture();
    ObjectNode view = OntologyScopedRelationAdoptionTest.project(f);
    ObjectNode catalog = OntologyReviewedCompositionTest.N.objectNode(); catalog.set("derivedView", view);
    String item = view.at("/scopedRelations/adoptedItems/0/itemRef").asText();
    ObjectNode reading;
    String markdown, html;
    try {
      reading = (ObjectNode) OntologyReviewedCompositionPresentation.class.getMethod("scopedReading", ObjectNode.class).invoke(null, catalog);
      markdown = (String) OntologyReviewedCompositionPresentation.class.getMethod("scopedMarkdown", ObjectNode.class).invoke(null, catalog);
      html = (String) OntologyReviewedCompositionPresentation.class.getMethod("scopedHtml", ObjectNode.class).invoke(null, catalog);
    } catch (NoSuchMethodException e) { throw new AssertionError("Formal scoped relation presentation is missing", e); }
    assertThat(reading.at("/scopedRelations/adoptedItems/0/itemRef").asText()).isEqualTo(item);
    assertThat(reading.path("itemIndex").has(item)).isTrue();
    assertThat(markdown).contains(item);
    assertThat(html).contains("business-view-data", "scoped-relation-data", item);
    assertThat(view.path("effectiveCatalog")).isEqualTo(f.view().path("effectiveCatalog"));
  }
}
