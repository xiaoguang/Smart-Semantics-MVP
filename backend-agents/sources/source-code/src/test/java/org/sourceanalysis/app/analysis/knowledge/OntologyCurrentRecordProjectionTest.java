package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordProjection.project;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OntologyCurrentRecordProjectionTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String CURRENT_ID =
      "current:75fd135ab91d5901b8f742d682c8a90f5858d74bd7488e64c0d88f15508e3f4e";

  // Catches lost private payload, incomplete typed rewrites, and changed historical ID identity.
  @Test
  void projectsCompleteRetainedRelationThroughExactForwardMappings() throws Exception {
    ObjectNode nativeRecord = fixture();
    ObjectNode origin = origin();
    ObjectNode facet =
        object("{\"operation\":\"SAVED_OPERATION\",\"relationFacet\":\"SAVED_FACET\"}");
    ObjectNode beforeNative = nativeRecord.deepCopy();
    ObjectNode beforeOrigin = origin.deepCopy();
    ObjectNode beforeFacet = facet.deepCopy();
    Map<String, String> dependencies = dependencies();
    Map<String, String> remaps =
        Map.of("current:a", "object:accepted-a", "current:b", "object:accepted-b");

    ObjectNode actual = project(nativeRecord, origin, dependencies, remaps, facet);

    assertThat(actual.path("id").asText()).isEqualTo(CURRENT_ID);
    assertThat(actual.path("key").asText()).isEqualTo(CURRENT_ID);
    for (String path :
        new String[] {
          "/from",
          "/parentRef",
          "/referenceDirection/fromRef",
          "/businessDirection/toRef",
          "/connections/0/holderRef",
          "/connections/1/targetRef"
        }) {
      assertThat(actual.at(path).asText()).as(path).isEqualTo("object:accepted-a");
    }
    for (String path :
        new String[] {
          "/to",
          "/ownerRef",
          "/referenceDirection/toRef",
          "/businessDirection/fromRef",
          "/connections/0/targetRef",
          "/connections/1/holderRef"
        }) {
      assertThat(actual.at(path).asText()).as(path).isEqualTo("object:accepted-b");
    }
    assertThat(actual.path("documentRef").asText()).isEqualTo("current:document");
    assertThat(actual.path("contentParent").asText()).isEqualTo("current:document");
    assertThat(actual.path("originalFrom").asText()).isEqualTo("history:from");
    assertThat(actual.path("originalTo").asText()).isEqualTo("native:b");
    assertThat(actual.path("operation").asText()).isEqualTo("SAVED_OPERATION");
    assertThat(actual.path("relationFacet").asText()).isEqualTo("SAVED_FACET");
    for (String field :
        new String[] {
          "quote",
          "sourceReview",
          "support",
          "operationScope",
          "metadata",
          "candidateState",
          "adoptionState",
          "sourceReviewState",
          "formalState",
          "candidate",
          "adopted",
          "sourceReviewed",
          "formallyAdmitted",
          "conditions",
          "fieldConnections"
        }) {
      assertThat(actual.get(field)).as(field).isEqualTo(beforeNative.get(field));
    }
    assertThat(actual.at("/connections/0/quote"))
        .isEqualTo(beforeNative.at("/connections/0/quote"));
    assertThat(actual.at("/connections/1/correctSibling"))
        .isEqualTo(beforeNative.at("/connections/1/correctSibling"));
    assertThat(actual.at("/referenceDirection/explanation"))
        .isEqualTo(beforeNative.at("/referenceDirection/explanation"));
    assertThat(nativeRecord).isEqualTo(beforeNative);
    assertThat(origin).isEqualTo(beforeOrigin);
    assertThat(facet).isEqualTo(beforeFacet);
    assertThat(dependencies).isEqualTo(dependencies());
    ((ObjectNode) actual.path("sourceReview")).put("scope", "changed-copy");
    assertThat(nativeRecord).isEqualTo(beforeNative);
  }

  // Catches rejection of legitimate repeated endpoints and accidental mutation without a witness.
  @Test
  void preservesSelfLoopsAndAbsentOptionalWitnessValues() throws Exception {
    ObjectNode record = fixture();
    record.put("to", "native:a");
    record.remove("originalFrom");
    record.put("originalTo", "history:to");
    ObjectNode result = project(record, origin(), dependencies(), Map.of(), null);
    assertThat(result.path("from").asText()).isEqualTo("current:a");
    assertThat(result.path("to").asText()).isEqualTo("current:a");
    assertThat(result.path("originalFrom").asText()).isEqualTo("native:a");
    assertThat(result.path("originalTo").asText()).isEqualTo("history:to");
    assertThat(result.path("operation").asText()).isEqualTo("NATIVE_OPERATION");
    assertThat(result.has("relationFacet")).isFalse();
  }

  // Catches using the public card as a substitute for the source-rich private editing baseline.
  @Test
  void existingPublicProjectionMatchesTheForwardRecordWithoutErasingPrivateEvidence()
      throws Exception {
    ObjectNode nativeRecord =
        object(
            """
            {"key":"native:relation","kind":"relations","name":"Fixture relation",
             "from":"native:a","to":"native:b","quote":"private exact quote",
             "operationScope":"private saved scope","sourceReview":{"assessment":"NOT_CONFIRMED"},
             "candidateState":"CANDIDATE","adoptionState":"NOT_ADOPTED"}
            """);
    ObjectNode current =
        project(
            nativeRecord, origin(), dependencies(), Map.of("current:a", "object:accepted-a"), null);
    ObjectNode derived =
        object("{\"effectiveCatalog\":{\"relations\":[]},\"presentationData\":{}}");
    ((ObjectNode) derived.path("effectiveCatalog")).withArray("relations").add(current);
    ObjectNode expected =
        object(
            """
            {"kind":"relations","name":"Fixture relation","from":"object:accepted-a","to":"current:b",
             "originalFrom":"native:a","originalTo":"native:b",
             "candidateState":"CANDIDATE","adoptionState":"NOT_ADOPTED"}
            """);
    expected.put("key", CURRENT_ID).put("id", CURRENT_ID);

    assertThat(
            OntologyCatalogPublisher.publicBusinessView(derived)
                .at("/effectiveCatalog/relations/0"))
        .isEqualTo(expected);
    assertThat(current.path("quote").asText()).isEqualTo("private exact quote");
    assertThat(current.path("operationScope").asText()).isEqualTo("private saved scope");
    assertThat(current.at("/sourceReview/assessment").asText()).isEqualTo("NOT_CONFIRMED");
  }

  // Catches conflating the historical dependency paths with later endpoint-binding paths.
  @Test
  void acceptedBindingsRemapOnlyAlreadyCurrentFieldConnectionReferences() throws Exception {
    ObjectNode nativeRecord = fixture();
    nativeRecord
        .withArray("fieldConnections")
        .addObject()
        .put("holderRef", "current:a")
        .put("targetRef", "current:b")
        .put("explanation", "current:a");
    ObjectNode result =
        project(
            nativeRecord,
            origin(),
            dependencies(),
            Map.of("current:a", "object:accepted-a", "current:b", "object:accepted-b"),
            null);
    assertThat(result.at("/fieldConnections/0/holderRef").asText()).isEqualTo("native:a");
    assertThat(result.at("/fieldConnections/0/targetRef").asText()).isEqualTo("native:b");
    assertThat(result.at("/fieldConnections/1/holderRef").asText()).isEqualTo("object:accepted-a");
    assertThat(result.at("/fieldConnections/1/targetRef").asText()).isEqualTo("object:accepted-b");
    assertThat(result.at("/fieldConnections/1/explanation").asText()).isEqualTo("current:a");
  }

  // Catches a synthetic fallback ID that would hide an unresolved dependency.
  @Test
  void rejectsMissingDependencyAtEveryRegisteredTypedPath() throws Exception {
    for (String pointer :
        new String[] {
          "/from",
          "/to",
          "/documentRef",
          "/parentRef",
          "/ownerRef",
          "/contentParent",
          "/referenceDirection/fromRef",
          "/referenceDirection/toRef",
          "/businessDirection/fromRef",
          "/businessDirection/toRef",
          "/connections/0/holderRef",
          "/connections/0/targetRef"
        }) {
      ObjectNode record = fixture();
      int slash = pointer.lastIndexOf('/');
      ((ObjectNode) record.at(pointer.substring(0, slash)))
          .put(pointer.substring(slash + 1), "native:missing");
      assertThatThrownBy(() -> project(record, origin(), dependencies(), Map.of(), null))
          .as(pointer)
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  // Catches endpoint alias chains, many-native ambiguity and unrelated accepted bindings.
  @Test
  void rejectsAmbiguousOrInapplicableMappings() {
    assertThatThrownBy(
            () ->
                project(
                    fixture(),
                    origin(),
                    dependencies(),
                    Map.of("current:a", "current:b", "current:b", "object:final"),
                    null))
        .isInstanceOf(IllegalArgumentException.class);
    Map<String, String> duplicate = new LinkedHashMap<>(dependencies());
    duplicate.put("native:b", "current:a");
    assertThatThrownBy(() -> project(fixture(), origin(), duplicate, Map.of(), null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                project(
                    fixture(),
                    origin(),
                    dependencies(),
                    Map.of("current:unreferenced", "object:accepted"),
                    null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  // Catches permissive shape coercion or witness objects becoming an arbitrary record patch.
  @Test
  void rejectsMalformedRelationOriginTypedFieldsAndWitnesses() throws Exception {
    ObjectNode badKind = fixture().put("kind", "objects");
    ObjectNode badOrigin = object("{}");
    ObjectNode badRef = fixture().put("ownerRef", 5);
    ObjectNode badConnections = fixture().put("connections", "not-an-array");
    ObjectNode badDirection = fixture().put("referenceDirection", "not-an-object");
    for (ObjectNode record : new ObjectNode[] {badKind, badRef, badConnections, badDirection}) {
      assertThatThrownBy(() -> project(record, origin(), dependencies(), Map.of(), null))
          .isInstanceOf(IllegalArgumentException.class);
    }
    assertThatThrownBy(() -> project(fixture(), badOrigin, dependencies(), Map.of(), null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                project(
                    fixture(),
                    origin(),
                    dependencies(),
                    Map.of(),
                    object("{\"meaning\":\"invented\"}")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                project(
                    fixture(),
                    origin(),
                    dependencies(),
                    Map.of(),
                    object("{\"operation\":{\"name\":\"unsupported\"}}")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode fixture() throws Exception {
    return object(
        """
        {"key":"native:relation","id":"old:id","kind":"relations","name":"Fixture relation",
         "from":"native:a","to":"native:b","documentRef":"native:document",
         "parentRef":"native:a","ownerRef":"native:b","contentParent":"native:document",
         "originalFrom":"history:from","operation":"NATIVE_OPERATION","operationScope":"saved private scope",
         "referenceDirection":{"fromRef":"native:a","toRef":"native:b","explanation":"native:a"},
         "businessDirection":{"fromRef":"native:b","toRef":"native:a"},
         "connections":[{"holderRef":"native:a","targetRef":"native:b","quote":"saved quote"},
                        {"holderRef":"native:b","targetRef":"native:a","correctSibling":{"field":"kept"}}],
         "fieldConnections":[{"holderRef":"native:a","targetRef":"native:b"}],
         "quote":"native:a is literal source text","sourceReview":{"scope":"original","assessment":"NOT_CONFIRMED"},
         "support":[{"sourceRef":"native:a","quote":"exact support"},{"sourceRef":"source:2"}],
         "conditions":["second","first","second"],"metadata":{"from":"native:a"},
         "candidateState":"CANDIDATE","adoptionState":"NOT_ADOPTED","sourceReviewState":"SOURCE_REVIEWED",
         "formalState":"NOT_FORMALLY_ADMITTED","candidate":true,"adopted":false,"sourceReviewed":true,"formallyAdmitted":false}
        """);
  }

  private static ObjectNode origin() throws Exception {
    return object(
        "{\"checkpoint\":{\"runId\":\"fixture:run\",\"artifactId\":\"fixture:checkpoint\"},\"irrelevant\":\"not-in-identity\"}");
  }

  private static Map<String, String> dependencies() {
    return Map.of(
        "native:a", "current:a", "native:b", "current:b", "native:document", "current:document");
  }

  private static ObjectNode object(String json) throws Exception {
    return (ObjectNode) JSON.readTree(json);
  }
}
