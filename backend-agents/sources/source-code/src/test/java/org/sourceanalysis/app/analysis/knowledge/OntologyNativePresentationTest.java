package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

class OntologyNativePresentationTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;
  @Test void issueGuidedReaderAdvertisesCandidateQueryOnlyForItsOwnContract() {
    var keys = org.sourceanalysis.app.runtime.OntologyArtifactReader.receiptVisibleKeys("ontology-issue-guided-native-review");
    assertThat(keys.stream().map(Enum::name)).contains("ONTOLOGY_CANDIDATE_VIEW_HTML", "ONTOLOGY_VIEW_HTML");
    assertThat(org.sourceanalysis.app.runtime.OntologyArtifactReader.receiptVisibleKeys(OntologyNativeReadingHandoff.PRODUCER).stream().map(Enum::name))
        .doesNotContain("ONTOLOGY_CANDIDATE_VIEW_HTML");
  }
  @Test void candidateQueryPassesReaderGateAndViewsNameTheirDifferentPurpose() throws Exception {
    Class<?> reader = org.sourceanalysis.app.runtime.OntologyArtifactReader.class;
    var guard = reader.getDeclaredMethod("ontologyKey", org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.class); guard.setAccessible(true);
    assertThat(guard.invoke(null, org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML)).isEqualTo(true);
    var render = reader.getDeclaredMethod("nativeReviewHtml", ObjectNode.class); render.setAccessible(true);
    ObjectNode catalog = N.objectNode(), view = catalog.putObject("derivedView");
    var effective = view.putObject("effectiveCatalog"); effective.putArray("records");
    for (String category : java.util.List.of("objects", "relations", "properties", "actions", "rules", "measures", "metrics", "dimensions", "processes", "effects")) effective.putArray(category);
    String historical = (String) render.invoke(null, catalog);
    assertThat(historical).contains("<h1>业务本体全景</h1>");
    view.put("viewPurpose", "EFFECTIVE_BUSINESS");
    assertThat((String) render.invoke(null, catalog)).contains("<h1>有效业务本体</h1>");
    view.put("viewPurpose", "CANDIDATE_DIAGNOSTIC");
    assertThat((String) render.invoke(null, catalog)).contains("<h1>候选诊断图</h1>").doesNotContain("<h1>有效业务本体</h1>");
    view.remove("viewPurpose"); assertThat((String) render.invoke(null, catalog)).isEqualTo(historical);
  }
  @Test void nativeReaderAdvertisesOnlyActuallyImplementedViewFormats() {
    assertThat(org.sourceanalysis.app.runtime.OntologyArtifactReader.receiptVisibleKeys(OntologyNativeReadingHandoff.PRODUCER))
      .contains(org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
          org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN)
      .doesNotContain(org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING);
  }
  @Test void adoptedNativeFactsAndConnectionFacetsReachTheSameFormalGraph() throws Exception {
    ObjectNode view=N.objectNode(), effective=view.putObject("effectiveCatalog");
    var objects=effective.putArray("objects");
    objects.addObject().put("id","object:a").put("name","A");
    objects.addObject().put("id","object:b").put("name","B");
    var records=effective.putArray("records");objects.forEach(o->records.add(o.deepCopy()));
    effective.putArray("relations");
    var layer=view.putObject("scopedRelations");
    var fact=layer.putArray("adoptedItems").addObject().put("itemRef","native:fact")
      .put("kind","ASSOCIATION").put("fromRef","object:a").put("toRef","object:b")
      .put("scopeRef","scope:a").put("disposition","ADOPTED").put("semanticReview","ACCEPTED").put("sourceCheck","VERIFIED");
    fact.putObject("originalClaim").put("targetRef","object:a").put("text","Evidence-supported association");
    var facet=layer.putArray("facets").addObject().put("itemRef","native:connection")
      .put("ownerRelationRef","native:fact").put("facet","connections")
      .put("disposition","ADOPTED").put("semanticReview","ACCEPTED").put("sourceCheck","VERIFIED");
    facet.putObject("originalClaim").put("text","Exact field connection");
    facet.putArray("connections").addObject().put("sourceField","sourceId").put("targetField","id").put("meaning","Stored reference");
    ObjectNode plan=N.objectNode();var scope=plan.putArray("scopes").addObject().put("scopeRef","scope:a");
    scope.putArray("primaryRecordRefs").add("object:a");scope.putArray("contextRecordRefs").add("object:b");
    var method=OntologyReviewedComposition.class.getDeclaredMethod("attachNativePresentation",ObjectNode.class,ObjectNode.class);
    method.setAccessible(true);method.invoke(null,view,plan);
    assertThat(effective.path("objects")).hasSize(2);
    assertThat(effective.path("relations")).hasSize(1);
    assertThat(effective.at("/relations/0/connections/0/sourceField").asText()).isEqualTo("sourceId");
    assertThat(effective.at("/overviewGraph/edges/0/recordRef").asText()).isEqualTo("native:fact");
    assertThat(effective.at("/scopes/0/view/graph/edges")).hasSize(1);
    assertThat(layer.path("adoptedItems")).hasSize(1);
    ObjectNode directory = N.objectNode(); var originals = directory.putArray("records");
    var reviews = view.putObject("nativeReviews").putArray("members");
    for (String id : java.util.List.of("object:a", "object:b")) {
      var original = originals.addObject().put("recordRef", id).put("recordValidationState", "VALID_FOR_REVIEW");
      original.putArray("issues"); original.putObject("nativeValue").put("name", id.equals("object:a") ? "A" : "B");
      var review = reviews.addObject().put("recordRef", id).put("disposition", "ADOPTED");
      review.putObject("claim").put("disposition", "KEEP");
    }
    objects.forEach(row -> ((ObjectNode) row).put("kind", "objects"));
    records.forEach(row -> { if (!row.has("kind")) ((ObjectNode) row).put("kind", "objects"); });
    var qualified = OntologyReviewedComposition.projectIssueGuidedMembership(directory, view, N.objectNode(), plan);
    assertThat(qualified.path("effectiveMembership")).hasSize(3);
    assertThat(OntologyReviewedComposition.issueGuidedViewForMembership(qualified, false).at("/effectiveCatalog/overviewGraph/edges")).hasSize(1);
    ((ObjectNode) reviews.get(1)).put("disposition", "CANDIDATE");
    qualified = OntologyReviewedComposition.projectIssueGuidedMembership(directory, view, N.objectNode(), plan);
    assertThat(qualified.at("/issueDispositions/native:fact/status").asText()).isEqualTo("DEPENDENCY_NOT_EFFECTIVE");
    assertThat(OntologyReviewedComposition.issueGuidedViewForMembership(qualified, false).at("/effectiveCatalog/overviewGraph/edges")).isEmpty();
  }

  @Test void graphUsesExactEndpointsAndScopeMembershipWithoutMergingNames() throws Exception {
    ObjectNode view=N.objectNode();var effective=view.putObject("effectiveCatalog");
    var objects=effective.putArray("objects");objects.addObject().put("id","object:a").put("name","Same label");
    objects.addObject().put("id","object:b").put("name","Same label");
    var records=effective.putArray("records");objects.forEach(o->records.add(o.deepCopy()));
    records.addObject().put("id","property:a").put("kind","properties").put("name","Value").put("ownerRef","object:a");
    var relations=effective.putArray("relations");
    for(String id:new String[]{"relation:one","relation:two"})relations.addObject().put("id",id).put("kind","relations")
      .put("name",id).put("fromRef","object:a").put("toRef","object:b");
    relations.addObject().put("id","relation:missing").put("kind","relations").put("fromRef","object:a").put("toRef","missing");
    relations.forEach(r->records.add(r.deepCopy()));
    var scopePlan=N.objectNode();var scope=scopePlan.putArray("scopes").addObject().put("scopeRef","scope:a");
    scope.putArray("primaryRecordRefs").add("object:a").add("relation:one");
    scope.putArray("contextRecordRefs").add("object:b");
    java.lang.reflect.Method method;
    try{method=OntologyReviewedComposition.class.getDeclaredMethod("attachNativePresentation",ObjectNode.class,ObjectNode.class);}
    catch(NoSuchMethodException e){throw new AssertionError("Native formal output needs a mechanical graph for the existing template",e);}
    method.setAccessible(true);method.invoke(null,view,scopePlan);
    assertThat(effective.at("/overviewGraph/nodes")).hasSize(2);
    assertThat(effective.at("/overviewGraph/edges")).hasSize(2);
    assertThat(effective.at("/scopes/0/view/graph/edges")).hasSize(1);
    assertThat(effective.at("/scopes/0/view/graph/edges/0/recordRef").asText()).isEqualTo("relation:one");
    assertThat(objects.get(0).path("displayProperties")).hasSize(1);
    assertThat(objects.get(1).path("displayProperties")).isEmpty();
    assertThat(objects.get(0).has("contentParent")).isFalse();
    String html=new OntologyCatalogRenderer().htmlBusinessView(view);
    assertThat(html).contains("business-view-data","object:a","object:b","relation:one","property:a");
  }
}
