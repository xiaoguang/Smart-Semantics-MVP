package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct retained-review projection contract using non-procurement business records. */
class OntologyRetainedViewProjectionTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String PROJECTION =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRetainedViewProjection";
  private static final String CONTEXT = PROJECTION + "$VerifiedRetainedViewContext";

  @Test
  void appliesExactGroupsBindingsLiteralRowsAndLeafQuarantinesWithoutLosingLineage()
      throws Exception {
    Fixture fixture = fixture(false, false);
    ObjectNode derived = derive(fixture);

    assertThat(derived.path("schemaVersion").asText()).isEqualTo("ontology-derived-view-v1");
    JsonNode effective = derived.path("effectiveCatalog");
    assertThat(ids(effective.path("relations")))
        .containsExactly("r-reservation", "r-conditional", "r-stale", "r-stale-copy");
    assertThat(effective.at("/scopes/0/relationRefs"))
        .isEqualTo(JSON.valueToTree(List.of("r-reservation", "r-conditional", "r-reservation")));
    assertThat(effective.at("/relations/0/connections"))
        .isEqualTo(fixture.originalView().at("/relations/0/connections"));
    assertThat(effective.at("/relations/0/conditions"))
        .isEqualTo(fixture.originalView().at("/relations/0/conditions"));

    assertThat(ids(effective.path("objects")))
        .containsExactly("content-reservations", "content-help");
    assertThat(effective.at("/objects/0/definitionFacets"))
        .isEqualTo(
            JSON.valueToTree(
                List.of(
                    fixture.originalView().at("/objects/0"),
                    fixture.originalView().at("/objects/1"))));
    assertThat(ids(effective.path("records")))
        .contains("definition-account", "definition-note")
        .doesNotContain("p258");
    assertThat(effective.path("savedInputTables")).hasSize(1);
    assertThat(effective.at("/savedInputTables/0/columns"))
        .isEqualTo(
            JSON.valueToTree(
                List.of(
                    JSON.createObjectNode().put("title", "Amount").put("key", "lineAmount"),
                    JSON.createObjectNode().put("title", "Note").put("key", "shortNote"))));

    JsonNode presentation = derived.path("presentationData");
    assertThat(presentation.path("typeViews")).hasSize(3);
    assertThat(ids(presentation.at("/typeViews/0/contents/0/object/properties")))
        .containsExactly("definition-account");
    assertThat(ids(presentation.at("/typeViews/1/contents/0/object/properties")))
        .containsExactly("definition-note");
    assertThat(ids(presentation.at("/typeViews/2/contents/0/object/properties"))).isEmpty();
    assertThat(presentation.at("/typeViews/0/displayProperties")).isEmpty();
    assertThat(ids(presentation.at("/typeViews/1/displayProperties")))
        .containsExactly("unboundLabel");
    assertThat(presentation.at("/typeViews/2/displayProperties")).isEmpty();
    assertThat(presentation.at("/typeViews/0/savedLineObservations/0/title").asText())
        .isEqualTo("Public note");
    assertThat(presentation.at("/typeViews/0/savedLineObservations/0/key").asText())
        .isEqualTo("publicNote");
    assertThat(presentation.at("/typeViews/2/savedLineObservations/0/title").asText())
        .isEqualTo("Status text");

    for (int index = 0; index < 2; index++) {
      JsonNode before =
          fixture.originalPresentationData().at("/data/normalizedRecords/metrics/" + index);
      JsonNode after = presentation.at("/normalizedRecords/metrics/" + index);
      assertThat(after.path("meaning").isNull()).isTrue();
      assertThat(after.path("formula")).isEqualTo(before.path("formula"));
      assertThat(after.path("formalState")).isEqualTo(before.path("formalState"));
      assertThat(after.path("adoptionState")).isEqualTo(before.path("adoptionState"));
    }
    assertThat(derived.path("dispositions").findValuesAsText("status")).contains("APPLIED");
    assertThat(derived.path("memberEvidence").toString()).contains("p258");
    assertThat(derived.path("memberEvidence").toString())
        .contains("An archived reservation marker");
    assertThat(derived.path("memberEvidence").toString())
        .contains("Unsupported ratio explanation A");
    assertThat(derived.path("memberEvidence").toString()).contains("source/service-panel.vue");
    assertThat(fixture.originalView().at("/records/3/meaning").asText())
        .isEqualTo("An archived reservation marker");
  }

  @Test
  void holdsStaleFullBodyAndWrongOwnerOperationsWithoutBlockingValidSiblings() throws Exception {
    Fixture fixture = fixture(true, false);
    ObjectNode derived = derive(fixture);

    JsonNode effective = derived.path("effectiveCatalog");
    assertThat(ids(effective.path("relations"))).contains("r-stale", "r-stale-copy");
    assertThat(
            ids(derived.path("presentationData").at("/typeViews/2/contents/0/object/properties")))
        .isEmpty();
    assertThat(ids(derived.path("presentationData").at("/typeViews/2/displayProperties")))
        .contains("statusText");
    assertThat(
            ids(derived.path("presentationData").at("/typeViews/0/contents/0/object/properties")))
        .containsExactly("definition-account");
    assertThat(derived.path("dispositions").findValuesAsText("status"))
        .contains("APPLIED", "REJECTED");
  }

  @Test
  void doesNotInferALiteralObservationWhenTheNamedOperationIsMissing() throws Exception {
    ObjectNode derived = derive(fixture(false, true));
    JsonNode presentation = derived.path("presentationData");

    assertThat(ids(presentation.at("/typeViews/0/displayProperties"))).contains("publicNote");
    assertThat(presentation.at("/typeViews/0/savedLineObservations")).isEmpty();
    assertThat(ids(presentation.at("/typeViews/2/displayProperties"))).contains("statusText");
    assertThat(presentation.at("/typeViews/2/savedLineObservations")).isEmpty();
  }

  @Test
  void appliesOnlyTheReviewedTypeViewGroupAndKeepsAllFourOriginalViewsInLineage() throws Exception {
    Fixture fixture = fixture(false, false);
    ArrayNode inputViews = (ArrayNode) fixture.originalPresentationData().at("/data/typeViews");
    inputViews.add(
        typeView(
            "type-status-secondary",
            "content-reservations",
            List.of(field("secondaryStatus", "Secondary status"))));
    ObjectNode decision =
        JSON.createObjectNode()
            .put("schemaVersion", "private-type-view-decision-v1")
            .put("id", "service-type-view-group")
            .put("decision", "GROUP_TYPE_VIEWS_ONLY")
            .put("author", "finite source review")
            .put("sourceBasisKey", "fixture-source-basis")
            .put("canonicalKey", "type-reservation")
            .put("why", "same verified business type tuple");
    decision.putArray("members").add("type-reservation").add("type-compact");
    decision
        .putArray("proof")
        .addObject()
        .put("taskKey", "read-service")
        .put("originalObjectKey", "type-reservation")
        .put("recordJsonSha256", "e".repeat(64));
    decision.putArray("notEstablished").add("formal SAME");
    fixture.typeViewDecisions().set("reviewed-type-view-decision.json", decision);
    fixture
        .verifiedOperations()
        .add(operation("REVIEWED_TYPE_DISPLAY_GROUP", "typeViewDecisions", null));

    ObjectNode derived = derive(fixture);
    JsonNode views = derived.path("presentationData").path("typeViews");

    assertThat(views).hasSize(3);
    assertThat(ids(views))
        .containsExactly("type-reservation", "type-help", "type-status-secondary");
    assertThat(derived.path("memberEvidence").toString())
        .contains("type-reservation", "type-compact");
    assertThat(decision.path("notEstablished").get(0).asText()).isEqualTo("formal SAME");
  }

  @Test
  void derivesDisplayRowsFromOriginalFacetsBeforeRemovingOnlyBoundFields() throws Exception {
    Fixture fixture = fixture(false, false);
    ArrayNode inputViews = (ArrayNode) fixture.originalPresentationData().at("/data/typeViews");
    inputViews.forEach(view -> ((ObjectNode) view).remove("displayProperties"));

    ObjectNode derived = derive(fixture);

    assertThat(ids(derived.path("presentationData").at("/typeViews/1/displayProperties")))
        .containsExactly("unboundLabel");
    assertThat(derived.path("memberEvidence").toString()).contains("unboundLabel");
  }

  @Test
  void rewritesOnlyTypedScopeContextGroupReferencesAndPreservesOrder() throws Exception {
    Fixture fixture = fixture(false, false);
    ObjectNode scope = (ObjectNode) fixture.originalView().path("scopes").get(0);
    ObjectNode view = scope.putObject("view");
    ObjectNode contextGroups = view.putObject("contextGroups");
    contextGroups
        .putArray("business")
        .add("content-reservations-compact")
        .add("p258")
        .add("content-help")
        .add("content-reservations-compact");
    contextGroups.putArray("people").add("content-help").add("p258");
    view.put("summary", "content-reservations-compact and p258 remain quoted text");

    ObjectNode derived = derive(fixture);
    JsonNode effective = derived.path("effectiveCatalog");

    assertThat(effective.at("/scopes/0/view/contextGroups/business"))
        .isEqualTo(
            JSON.valueToTree(
                List.of("content-reservations", "content-help", "content-reservations")));
    assertThat(effective.at("/scopes/0/view/contextGroups/people"))
        .isEqualTo(JSON.valueToTree(List.of("content-help")));
    assertThat(effective.at("/scopes/0/view/summary").asText())
        .isEqualTo("content-reservations-compact and p258 remain quoted text");
  }

  @Test
  void deduplicatesOnlyExactReviewedGraphEdgesAndRemovesQuarantinedRecordEdges() throws Exception {
    Fixture fixture = fixture(false, false);
    ObjectNode originalView = fixture.originalView();
    ObjectNode overview = originalView.putObject("overviewGraph");
    ArrayNode overviewEdges = overview.putArray("edges");
    ObjectNode scope = (ObjectNode) originalView.path("scopes").get(0);
    ObjectNode graph = scope.putObject("view").putObject("graph");
    ArrayNode scopeEdges = graph.putArray("edges");

    ObjectNode canonical =
        graphEdge(
            "edge-reservation",
            "r-reservation",
            "content-reservations",
            "content-help",
            "active",
            List.of("content-reservations", "content-help"),
            List.of());
    ObjectNode exactAlias =
        graphEdge(
            "edge-reservation-copy",
            "r-reservation-copy",
            "content-reservations",
            "content-help",
            "active",
            List.of("content-reservations", "content-help"),
            List.of());
    ObjectNode differentCondition =
        graphEdge(
            "edge-conditional",
            "r-conditional",
            "content-reservations",
            "content-help",
            "archived",
            List.of("content-reservations", "content-help"),
            List.of());
    ObjectNode orderedSelfLoop =
        graphEdge(
            "edge-self-loop",
            "r-reservation",
            "content-reservations",
            "content-reservations",
            "active",
            List.of("content-reservations", "content-help", "content-reservations"),
            List.of("content-help"));
    ObjectNode isolatedFrom =
        graphEdge(
            "edge-isolated-from",
            "r-conditional",
            "p258",
            "content-help",
            "active",
            List.of("p258", "content-help"),
            List.of());
    ObjectNode isolatedTo =
        graphEdge(
            "edge-isolated-to",
            "r-conditional",
            "content-reservations",
            "p258",
            "active",
            List.of("content-reservations", "p258"),
            List.of());
    ObjectNode isolatedRecordRef =
        graphEdge(
            "edge-isolated-record-ref",
            "p258",
            "content-reservations",
            "content-help",
            "active",
            List.of("content-reservations", "content-help"),
            List.of());
    List<ObjectNode> originalEdges =
        List.of(
            canonical,
            exactAlias,
            differentCondition,
            orderedSelfLoop,
            isolatedFrom,
            isolatedTo,
            isolatedRecordRef);
    for (ObjectNode edge : originalEdges) {
      overviewEdges.add(edge.deepCopy());
      scopeEdges.add(edge.deepCopy());
    }

    ObjectNode derived = derive(fixture);
    for (String graphPath :
        List.of("/effectiveCatalog/overviewGraph", "/effectiveCatalog/scopes/0/view/graph")) {
      JsonNode edges = derived.at(graphPath + "/edges");
      assertThat(ids(edges))
          .containsExactly("edge-reservation", "edge-conditional", "edge-self-loop");
      assertThat(edges.get(0).path("recordRef").asText()).isEqualTo("r-reservation");
      assertThat(edges.get(1).at("/conditions/0").asText()).isEqualTo("archived");
      assertThat(edges.get(2).path("path"))
          .isEqualTo(
              JSON.valueToTree(
                  List.of("content-reservations", "content-help", "content-reservations")));
      assertThat(edges.get(2).path("intermediateRefs"))
          .isEqualTo(JSON.valueToTree(List.of("content-help")));
    }
    for (ObjectNode originalEdge : originalEdges) {
      assertThat(derived.path("memberEvidence").toString())
          .as(
              "the complete original edge %s remains private lineage",
              originalEdge.path("id").asText())
          .contains(originalEdge.toString());
    }
  }

  @Test
  void quarantinedFacetMeaningIsAlsoRemovedFromDisplayRowsWhenItsBindingIsRejected()
      throws Exception {
    Fixture fixture = fixture(false, false);
    ObjectNode rawProperty =
        (ObjectNode)
            fixture.originalPresentationData().at("/data/typeViews/0/facets/0/properties/1");
    String originalMeaning = "Verified label claim blocked by source review.";
    rawProperty.put("meaning", originalMeaning);
    fixture
        .originalPresentationData()
        .at("/data/typeViews")
        .forEach(view -> ((ObjectNode) view).remove("displayProperties"));

    ObjectNode rejectedBinding = (ObjectNode) fixture.ownerBindings().get(1);
    rejectedBinding.set("before", rawProperty.deepCopy());
    rejectedBinding
        .put("disposition", "REFERENCE_EXISTING_DEFINITION")
        .put("definitionRef", "definition-wrong-owner")
        .put("definitionSourceRecord", "definition-wrong-owner")
        .put("definitionSha256", sha256(definition("definition-wrong-owner", "content-help")));
    replaceOperation(
        fixture.verifiedOperations(),
        "LITERAL_SOURCE_OBSERVATION",
        1,
        operation("BIND_EXISTING_DEFINITION", "ownerBindings", 1));

    ObjectNode meaning =
        JSON.createObjectNode()
            .put("rawPointer", "/data/typeViews/0/facets/0/properties/1/meaning")
            .put("before", originalMeaning)
            .put("kind", "NAMED_MEANING_ISOLATION")
            .put("authority", "FINITE_SOURCE_REVIEW");
    fixture.meaningDispositions().add(meaning);
    fixture.verifiedOperations().add(operation("QUARANTINE_MEANING", "meaningDispositions", 2));

    ObjectNode derived = derive(fixture);
    JsonNode presentation = derived.path("presentationData");
    JsonNode facet = presentation.at("/typeViews/0/facets/0/properties/1");
    JsonNode displayRow = null;
    for (JsonNode row : presentation.at("/typeViews/0/displayProperties")) {
      if ("/data/typeViews/0/facets/0/properties/1".equals(row.path("rawPointer").asText())) {
        displayRow = row;
        break;
      }
    }

    assertThat(facet.path("meaning").isNull()).isTrue();
    assertThat(displayRow).isNotNull();
    assertThat(displayRow.path("meaning").isNull()).isTrue();
    assertThat(derived.path("memberEvidence").toString()).contains(originalMeaning);
    assertThat(derived.path("dispositions").findValuesAsText("status"))
        .contains("APPLIED", "REJECTED");
  }

  private static ObjectNode derive(Fixture fixture) throws Exception {
    Class<?> contextClass = Class.forName(CONTEXT);
    Constructor<?> constructor =
        contextClass.getDeclaredConstructor(
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            ArrayNode.class,
            ArrayNode.class,
            ArrayNode.class,
            ObjectNode.class);
    constructor.setAccessible(true);
    Object context =
        constructor.newInstance(
            fixture.originalView(),
            fixture.originalPresentationData(),
            fixture.relationGroups(),
            fixture.contentDecision(),
            fixture.isolatedRecords(),
            fixture.literalSavedInput(),
            fixture.ownerBindings(),
            fixture.meaningDispositions(),
            fixture.verifiedOperations(),
            fixture.typeViewDecisions());
    Method derive = Class.forName(PROJECTION).getDeclaredMethod("derive", contextClass);
    derive.setAccessible(true);
    return (ObjectNode) derive.invoke(null, context);
  }

  private static Fixture fixture(boolean staleOwner, boolean omitLiteralOperation)
      throws Exception {
    ObjectNode originalView = JSON.createObjectNode();
    ArrayNode objects = originalView.putArray("objects");
    ObjectNode firstContent = contentObject("content-reservations", "screen-reservations", "list");
    firstContent.putArray("properties").add("definition-account");
    ObjectNode secondContent =
        contentObject("content-reservations-compact", "screen-reservations", "compact");
    secondContent.putArray("properties").add("definition-note");
    ObjectNode helpContent = contentObject("content-help", "screen-help", "help");
    objects.add(firstContent).add(secondContent).add(helpContent);

    ObjectNode exactRelation = relation("r-reservation", "active");
    ObjectNode exactCopy = relation("r-reservation-copy", "active");
    ObjectNode conditional = relation("r-conditional", "archived");
    ObjectNode stale = relation("r-stale", "active");
    ObjectNode staleCopy = relation("r-stale-copy", "active");
    staleCopy.withArray("conditions").removeAll();
    staleCopy.withArray("conditions").add("active").add("signed-in");
    originalView
        .putArray("relations")
        .add(exactRelation)
        .add(exactCopy)
        .add(conditional)
        .add(stale)
        .add(staleCopy);
    originalView
        .putArray("scopes")
        .addObject()
        .putArray("relationRefs")
        .add("r-reservation-copy")
        .add("r-conditional")
        .add("r-reservation-copy");

    ArrayNode records = originalView.putArray("records");
    records.add(definition("definition-account", "content-reservations"));
    records.add(definition("definition-note", "content-reservations"));
    records.add(definition("definition-wrong-owner", "content-help"));
    ObjectNode isolatedRecord =
        JSON.createObjectNode()
            .put("id", "p258")
            .put("kind", "properties")
            .put("name", "Archived marker")
            .put("meaning", "An archived reservation marker");
    isolatedRecord.putArray("owners").add("content-reservations");
    records.add(isolatedRecord);
    ObjectNode siblingRecord =
        JSON.createObjectNode()
            .put("id", "sibling-record")
            .put("kind", "properties")
            .put("name", "Current marker")
            .put("meaning", "A current reservation marker");
    siblingRecord.putArray("owners").add("content-reservations");
    records.add(siblingRecord);

    ObjectNode originalPresentation = JSON.createObjectNode();
    ObjectNode data = originalPresentation.putObject("data");
    ArrayNode typeViews = data.putArray("typeViews");
    typeViews.add(
        typeView(
            "type-reservation",
            "content-reservations",
            List.of(field("accountName", "Account name"), field("publicNote", "Public note"))));
    typeViews.add(
        typeView(
            "type-compact",
            "content-reservations",
            List.of(field("memberNote", "Member note"), field("unboundLabel", "Unbound label"))));
    typeViews.add(
        typeView("type-help", "content-reservations", List.of(field("statusText", "Status text"))));
    ArrayNode metrics = data.putObject("normalizedRecords").putArray("metrics");
    metrics.add(metric("metric-total", "Unsupported ratio explanation A", "sum(lines)"));
    metrics.add(metric("metric-balance", "Unsupported ratio explanation B", "paid - due"));

    ObjectNode relationGroups = JSON.createObjectNode();
    relationGroups
        .putArray("groups")
        .add(group("r-reservation", "r-reservation-copy", relationBody(exactRelation)))
        .add(group("r-stale", "r-stale-copy", relationBody(stale)));
    relationGroups.putArray("postContentIdentityGroups");
    relationGroups
        .putArray("originalRelations")
        .addAll(
            List.of(
                exactRelation.deepCopy(),
                exactCopy.deepCopy(),
                conditional.deepCopy(),
                stale.deepCopy(),
                staleCopy.deepCopy()));
    ObjectNode contentDecision =
        JSON.createObjectNode()
            .put("decision", "GROUP_CONTENT_VIEWS_ONLY")
            .put("canonical", "content-reservations")
            .put("parent", "screen-reservations")
            .put("sharedMethodSha256", "c".repeat(64))
            .put("sharedFrontendSha256", "d".repeat(64))
            .put("basis", "Exact saved identities and same parent; preserve every view facet.");
    contentDecision
        .putArray("members")
        .add("content-reservations")
        .add("content-reservations-compact");

    ObjectNode isolated =
        JSON.createObjectNode()
            .put("decision", "ISOLATE_CONTRADICTORY_FIELD_KEEP_EXISTING_CORRECT_SIBLINGS");
    isolated.putArray("records").add(records.get(3).deepCopy());
    isolated.putArray("correctSiblingRefs").add("sibling-record");

    ObjectNode literal =
        JSON.createObjectNode()
            .put("ownerId", "content-reservations")
            .put("source", "EXISTING_LITERAL_FORM_FIELDS")
            .put("sourceKey", "s1")
            .put("bodySha256", "a".repeat(64))
            .put("startOffsetUtf16", 12)
            .put("endOffsetUtf16", 91)
            .put("quote", "memberName and lineAmount")
            .put("sourcePath", "source/service-panel.vue")
            .put("fullPersistenceMappingEstablished", false);
    literal
        .putArray("columns")
        .add(JSON.createObjectNode().put("title", "Amount").put("key", "lineAmount"))
        .add(JSON.createObjectNode().put("title", "Note").put("key", "shortNote"));

    ArrayNode ownerBindings = JSON.createArrayNode();
    addBinding(
        ownerBindings, originalPresentation, 0, 0, "content-reservations", "definition-account");
    addLiteralBinding(
        ownerBindings,
        originalPresentation,
        0,
        1,
        "content-reservations",
        "{ title: 'Public note', key: 'publicNote' }");
    addBinding(
        ownerBindings, originalPresentation, 1, 0, "content-reservations", "definition-note");
    if (staleOwner) {
      addBinding(
          ownerBindings,
          originalPresentation,
          2,
          0,
          "content-reservations",
          "definition-wrong-owner");
    } else {
      addLiteralBinding(
          ownerBindings,
          originalPresentation,
          2,
          0,
          "content-reservations",
          "{ title: 'Status text', key: 'statusText' }");
    }

    ArrayNode meaningDispositions = JSON.createArrayNode();
    for (int i = 0; i < 2; i++) {
      ObjectNode metric = (ObjectNode) metrics.get(i);
      ObjectNode disposition =
          JSON.createObjectNode()
              .put("rawPointer", "/data/normalizedRecords/metrics/" + i + "/meaning")
              .put("before", metric.path("meaning").asText())
              .put("kind", "NAMED_MEANING_ISOLATION")
              .put("authority", "FINITE_SOURCE_REVIEW");
      disposition.set("formula", metric.path("formula").deepCopy());
      disposition.putArray("evidence").addObject().put("kind", "ORIGINAL_RECORD_FIELD");
      meaningDispositions.add(disposition);
    }
    ArrayNode operations = JSON.createArrayNode();
    operations.add(operation("REVIEWED_RELATION_DISPLAY_GROUPS", "relationGroups", null));
    operations.add(operation("REVIEWED_CONTENT_GROUP", "contentGroup", null));
    operations.add(operation("QUARANTINE_RECORD", "recordDispositions", null));
    operations.add(operation("LITERAL_SOURCE_INPUTS", "literalSavedInputs", null));
    operations.add(operation("BIND_EXISTING_DEFINITION", "ownerBindings", 0));
    if (!omitLiteralOperation) {
      operations.add(operation("LITERAL_SOURCE_OBSERVATION", "ownerBindings", 1));
    }
    operations.add(operation("BIND_EXISTING_DEFINITION", "ownerBindings", 2));
    if (staleOwner) {
      operations.add(operation("BIND_EXISTING_DEFINITION", "ownerBindings", 3));
    } else if (!omitLiteralOperation) {
      operations.add(operation("LITERAL_SOURCE_OBSERVATION", "ownerBindings", 3));
    }
    operations.add(operation("QUARANTINE_MEANING", "meaningDispositions", 0));
    operations.add(operation("QUARANTINE_MEANING", "meaningDispositions", 1));
    ObjectNode typeViewDecisions = JSON.createObjectNode();
    typeViewDecisions.putArray("groups");
    return new Fixture(
        originalView,
        originalPresentation,
        relationGroups,
        contentDecision,
        isolated,
        literal,
        ownerBindings,
        meaningDispositions,
        operations,
        typeViewDecisions);
  }

  private static ObjectNode contentObject(String id, String parent, String facet) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("id", id)
            .put("kind", "CONTENT_VIEW")
            .put("displayRole", "CONTENT")
            .put("contentParent", parent)
            .put("name", facet);
    value.putArray("contentRefs").add(id + "-ref");
    value.putArray("properties");
    value.putArray("facets").addObject().put("id", facet + "-facet").put("name", facet);
    return value;
  }

  private static ObjectNode relation(String id, String condition) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("id", id)
            .put("kind", "relation")
            .put("name", "Reservation has work item")
            .put("from", "content-reservations")
            .put("to", "content-help")
            .put("meaning", "A reservation references a service item.");
    value.putArray("owners").add("content-reservations").add("content-help");
    value.putArray("conditions").add(condition);
    value
        .putArray("connections")
        .addObject()
        .put("source", "reservationId")
        .put("target", "workItem.reservationId");
    value
        .putArray("intermediateRefs")
        .add("content-reservations")
        .add("content-help")
        .add("content-reservations");
    return value;
  }

  private static ObjectNode graphEdge(
      String id,
      String recordRef,
      String from,
      String to,
      String condition,
      List<String> path,
      List<String> intermediateRefs) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("id", id)
            .put("recordRef", recordRef)
            .put("from", from)
            .put("to", to);
    value.putArray("conditions").add(condition);
    value.set("path", JSON.valueToTree(path));
    value.set("intermediateRefs", JSON.valueToTree(intermediateRefs));
    value
        .putArray("connections")
        .addObject()
        .put("source", "holderReference")
        .put("target", "recordIdentity");
    return value;
  }

  private static ObjectNode relationBody(ObjectNode relation) {
    ObjectNode body = relation.deepCopy();
    body.remove("id");
    return body;
  }

  private static ObjectNode group(String canonical, String member, ObjectNode body) {
    ObjectNode value = JSON.createObjectNode().put("canonical", canonical);
    value.putArray("members").add(canonical).add(member);
    value.set("body", body.deepCopy());
    return value;
  }

  private static ObjectNode definition(String id, String owner) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("id", id)
            .put("kind", "properties")
            .put("name", id)
            .put("meaning", "Existing definition " + id);
    value.putArray("owners").add(owner);
    return value;
  }

  private static ObjectNode field(String key, String title) {
    return JSON.createObjectNode()
        .put("key", key)
        .put("title", title)
        .put("meaning", "A display-only field label.");
  }

  private static ObjectNode typeView(String id, String contentRef, List<ObjectNode> properties) {
    ObjectNode view = JSON.createObjectNode().put("id", id).put("contentRef", contentRef);
    ArrayNode display = view.putArray("displayProperties");
    properties.forEach(item -> display.add(item.deepCopy()));
    ArrayNode facets = view.putArray("facets");
    ObjectNode facet = facets.addObject().put("id", id + "-facet");
    facet.putArray("properties").addAll(properties.stream().map(ObjectNode::deepCopy).toList());
    ObjectNode content =
        view.putArray("contents").addObject().put("contentRef", contentRef).putObject("object");
    content.putArray("properties");
    return view;
  }

  private static void addBinding(
      ArrayNode bindings,
      ObjectNode payload,
      int typeViewIndex,
      int propertyIndex,
      String contentRef,
      String definitionRef)
      throws Exception {
    JsonNode before =
        payload.at("/data/typeViews/" + typeViewIndex + "/facets/0/properties/" + propertyIndex);
    ObjectNode binding =
        JSON.createObjectNode()
            .put(
                "rawPointer",
                "/data/typeViews/" + typeViewIndex + "/facets/0/properties/" + propertyIndex)
            .put("headRef", contentRef)
            .put("contentRef", contentRef)
            .put("key", before.path("key").asText())
            .put("disposition", "REFERENCE_EXISTING_DEFINITION")
            .put("definitionRef", definitionRef)
            .put("definitionSourceRecord", definitionRef)
            .put("definitionSha256", sha256(definition(definitionRef, contentRef)));
    binding.set("before", before.deepCopy());
    binding.putArray("evidence").addObject().put("witnessRef", "w-" + before.path("key").asText());
    bindings.add(binding);
  }

  private static void addLiteralBinding(
      ArrayNode bindings,
      ObjectNode payload,
      int typeViewIndex,
      int propertyIndex,
      String contentRef,
      String quote) {
    JsonNode before =
        payload.at("/data/typeViews/" + typeViewIndex + "/facets/0/properties/" + propertyIndex);
    ObjectNode binding =
        JSON.createObjectNode()
            .put(
                "rawPointer",
                "/data/typeViews/" + typeViewIndex + "/facets/0/properties/" + propertyIndex)
            .put("headRef", contentRef)
            .put("contentRef", contentRef)
            .put("key", before.path("key").asText())
            .put("disposition", "KEEP_LITERAL_LINE_OBSERVATION_WITHOUT_NEW_DEFINITION");
    binding.set("before", before.deepCopy());
    binding
        .putArray("evidence")
        .addObject()
        .put("witnessRef", "w-" + before.path("key").asText())
        .put("quote", quote);
    bindings.add(binding);
  }

  private static ObjectNode operation(String kind, String decisionKey, Integer index) {
    ObjectNode value = JSON.createObjectNode().put("kind", kind).put("decisionKey", decisionKey);
    if (index == null) value.putNull("index");
    else value.put("index", index);
    return value;
  }

  private static void replaceOperation(
      ArrayNode operations, String kind, int index, ObjectNode replacement) {
    for (int i = 0; i < operations.size(); i++) {
      JsonNode candidate = operations.get(i);
      if (kind.equals(candidate.path("kind").asText())
          && "ownerBindings".equals(candidate.path("decisionKey").asText())
          && candidate.path("index").asInt(-1) == index) {
        operations.set(i, replacement);
        return;
      }
    }
    throw new AssertionError("expected operation to replace");
  }

  private static ObjectNode metric(String id, String meaning, String expression) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("id", id)
            .put("kind", "metrics")
            .put("meaning", meaning)
            .put("formalState", "NOT_FORMALLY_ADMITTED")
            .put("adoptionState", "NOT_ADOPTED")
            .put("sourceReviewState", "SOURCE_REVIEWED");
    value
        .putObject("formula")
        .put("expression", expression)
        .putArray("operands")
        .add("work-item")
        .add("reservation");
    return value;
  }

  private static List<String> ids(JsonNode values) {
    java.util.ArrayList<String> result = new java.util.ArrayList<>();
    values.forEach(
        value -> {
          String id = value.path("id").asText();
          if (id.isEmpty()) id = value.path("key").asText(value.asText());
          result.add(id);
        });
    return result;
  }

  private static String sha256(JsonNode value) throws Exception {
    byte[] bytes = new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray();
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private record Fixture(
      ObjectNode originalView,
      ObjectNode originalPresentationData,
      ObjectNode relationGroups,
      ObjectNode contentDecision,
      ObjectNode isolatedRecords,
      ObjectNode literalSavedInput,
      ArrayNode ownerBindings,
      ArrayNode meaningDispositions,
      ArrayNode verifiedOperations,
      ObjectNode typeViewDecisions) {}
}
