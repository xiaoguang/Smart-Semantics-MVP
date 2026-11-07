package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryRequest;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryCoordinator;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationContext;

class OntologyTransitiveConflictTest {
  @org.junit.jupiter.api.io.TempDir java.nio.file.Path journal;

  @Test
  void unconditionalTransitiveConflictKeepsEveryDefinitionSeparateAndQuarantinesTheConflict() {
    ObjectNode catalog =
        consolidate(
            List.of(
                outcome("A", response("A")),
                outcome("B", response("B")),
                outcome("C", response("C"))),
            List.of(
                outcome("pair-ab", correspondence("pair-ab", "A", "B", "SAME_BUSINESS_TYPE", null)),
                outcome("pair-bc", correspondence("pair-bc", "B", "C", "SAME_BUSINESS_TYPE", null)),
                outcome(
                    "pair-ac",
                    correspondence("pair-ac", "A", "C", "DIFFERENT_BUSINESS_TYPE", null))));

    assertThat(catalogIds(catalog, "A", "objectTypes"))
        .isNotEqualTo(catalogIds(catalog, "B", "objectTypes"));
    assertThat(catalogIds(catalog, "B", "objectTypes"))
        .isNotEqualTo(catalogIds(catalog, "C", "objectTypes"));
    assertThat(catalogIds(catalog, "A", "objectTypes"))
        .isNotEqualTo(catalogIds(catalog, "C", "objectTypes"));
    assertThat(scopedDefinitions(catalog))
        .containsExactlyInAnyOrder("A:objectTypes:E1", "B:objectTypes:E1", "C:objectTypes:E1");
    assertThat(catalog.path("conflicts"))
        .anySatisfy(
            conflict -> {
              assertThat(conflict.path("effectiveState").asText()).isEqualTo("QUARANTINED");
              assertThat(conflict.path("leftRef").asText()).isNotBlank();
              assertThat(conflict.path("rightRef").asText()).isNotBlank();
              assertThat(conflict.toString()).contains("pair-ac");
            });

    ObjectNode reversed =
        consolidate(
            List.of(
                outcome("C", response("C")),
                outcome("B", response("B")),
                outcome("A", response("A"))),
            List.of(
                outcome(
                    "pair-ac",
                    correspondence("pair-ac", "A", "C", "DIFFERENT_BUSINESS_TYPE", null)),
                outcome("pair-bc", correspondence("pair-bc", "B", "C", "SAME_BUSINESS_TYPE", null)),
                outcome(
                    "pair-ab", correspondence("pair-ab", "A", "B", "SAME_BUSINESS_TYPE", null))));
    assertThat(reversed.toString()).isEqualTo(catalog.toString());
  }

  @Test
  void positiveUnconditionalTransitiveEquivalenceProducesOneCatalogId() {
    ObjectNode catalog =
        consolidate(
            List.of(
                outcome("A", response("A")),
                outcome("B", response("B")),
                outcome("C", response("C"))),
            List.of(
                outcome("pair-ab", correspondence("pair-ab", "A", "B", "SAME_BUSINESS_TYPE", null)),
                outcome(
                    "pair-bc", correspondence("pair-bc", "B", "C", "SAME_BUSINESS_TYPE", null))));

    assertThat(catalogIds(catalog, "A", "objectTypes"))
        .isEqualTo(catalogIds(catalog, "B", "objectTypes"))
        .isEqualTo(catalogIds(catalog, "C", "objectTypes"));
    assertThat(catalog.path("conflicts")).isEmpty();
    assertThat(scopedDefinitions(catalog))
        .containsExactlyInAnyOrder("A:objectTypes:E1", "B:objectTypes:E1", "C:objectTypes:E1");
  }

  @Test
  void conditionalDifferenceWithUnknownScopeDoesNotContradictAnUnconditionalSame() {
    ObjectNode catalog =
        consolidate(
            List.of(
                outcome("A", response("A")),
                outcome("B", response("B")),
                outcome("C", response("C"))),
            List.of(
                outcome("pair-ab", correspondence("pair-ab", "A", "B", "SAME_BUSINESS_TYPE", null)),
                outcome(
                    "pair-ac",
                    correspondence(
                        "pair-ac", "A", "C", "DIFFERENT_BUSINESS_TYPE", "unknown-scope"))));

    assertThat(catalogIds(catalog, "A", "objectTypes"))
        .isEqualTo(catalogIds(catalog, "B", "objectTypes"));
    assertThat(catalogIds(catalog, "A", "objectTypes"))
        .isNotEqualTo(catalogIds(catalog, "C", "objectTypes"));
    JsonNode edge = correspondence(catalog, "A", "C");
    assertThat(edge).isNotNull();
    assertThat(edge.path("conditionRefs"))
        .extracting(JsonNode::asText)
        .containsExactly("unknown-scope");
    assertThat(catalog.path("conflicts")).isEmpty();
  }

  @Test
  void zeroPairDiscoveryAcceptsAnEmptySelectionAndProducesAProviderFreeLocalCatalog() {
    OntologyPublicationContext context = OntologyT09T11Fixture.context();
    OntologyEvidenceCorpus allEntries = OntologyT09T11Fixture.corpus(context);
    OntologyEvidenceCorpus oneEntry =
        new OntologyEvidenceCorpus(allEntries.sourceKey(), Map.of("A", allEntries.entry("A")));
    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(oneEntry, OntologyT09T11Fixture.PROFILE);
    var command = new OntologyT09T11Fixture.DynamicCommand();
    var configuration =
        OntologyT09T11Fixture.config(
            journal, command, context.outputRunId(), OntologyT09T11Fixture.IDENTITY);
    var first =
        new OntologyTaskExecutor(configuration)
            .execute(
                OntologyT09T11Fixture.realSingletonRequests(oneEntry, manifest),
                "ontologySingleEntry");
    int before = command.calls();
    var result =
        new OntologyDiscoveryCoordinator(configuration)
            .discover(new OntologyDiscoveryRequest(oneEntry, manifest, first, Set.of(), context));
    assertThat(manifest.pairs()).isEmpty();
    assertThat(result.pairResults().outcomes()).isEmpty();
    assertThat(command.calls()).isEqualTo(before);
    assertThat(result.catalog().path("isolatedFailures")).isEmpty();
  }

  private static ObjectNode consolidate(
      List<OntologyJobOutcome> singles, List<OntologyJobOutcome> pairs) {
    return new OntologyCatalogConsolidator()
        .consolidate(new OntologyRoundResultSet(singles), new OntologyRoundResultSet(pairs));
  }

  private static OntologyJobOutcome outcome(String taskRef, ObjectNode response) {
    return OntologyT09T11Fixture.success(taskRef, response);
  }

  private static ObjectNode response(String taskRef) {
    ObjectNode response = OntologyT03T04T05Fixture.fullEmptyResponse(taskRef, "SINGLE_ENTRY");
    ObjectNode type = response.with("ontology").withArray("objectTypes").addObject();
    type.put("localId", "E1")
        .put("name", "E1")
        .put("meaning", "meaning")
        .put("nature", "BUSINESS_INTERPRETATION")
        .put("businessThing", "E1")
        .put("responsibility", "responsibility")
        .put("instanceHandling", "identified")
        .put("modelingKind", "ENTITY")
        .putNull("baseObjectRef");
    for (String field :
        List.of(
            "useRefs",
            "conditionRefs",
            "factRefs",
            "limitations",
            "typeDiscriminators",
            "candidateRefs")) type.putArray(field);
    return response;
  }

  private static ObjectNode correspondence(
      String taskRef, String leftTask, String rightTask, String decision, String condition) {
    ObjectNode response = OntologyT03T04T05Fixture.fullEmptyResponse(taskRef, "PAIR_ENTRY");
    ObjectNode value = response.withArray("correspondences").addObject();
    value
        .put("localId", "C-" + taskRef)
        .put("leftTaskRef", leftTask)
        .put("rightTaskRef", rightTask)
        .put("leftObjectRef", "E1")
        .put("rightObjectRef", "E1")
        .put("decision", decision)
        .put("reason", "explicit");
    if (condition == null) value.putArray("conditionRefs");
    else value.putArray("conditionRefs").add(condition);
    value.putArray("factRefs");
    value.putArray("limitations");
    return response;
  }

  private static String catalogIds(ObjectNode catalog, String task, String category) {
    for (JsonNode record : catalog.path("records")) {
      JsonNode direct = record.path("taskScopedRef");
      if (task.equals(direct.path("taskRef").asText())
          && category.equals(direct.path("category").asText())) {
        return record.path("catalogId").asText();
      }
      for (JsonNode original : record.path("originals")) {
        JsonNode ref = original.path("taskScopedRef");
        if (task.equals(ref.path("taskRef").asText())
            && category.equals(ref.path("category").asText())) {
          return record.path("catalogId").asText();
        }
      }
    }
    return "";
  }

  private static Set<String> scopedDefinitions(ObjectNode catalog) {
    Set<String> result = new HashSet<>();
    for (JsonNode record : catalog.path("records")) {
      addRef(result, record.path("taskScopedRef"));
      for (JsonNode original : record.path("originals"))
        addRef(result, original.path("taskScopedRef"));
    }
    return result;
  }

  private static void addRef(Set<String> result, JsonNode ref) {
    if (ref.isObject()) {
      result.add(
          ref.path("taskRef").asText()
              + ":"
              + ref.path("category").asText()
              + ":"
              + ref.path("localId").asText());
    }
  }

  private static JsonNode correspondence(ObjectNode catalog, String leftTask, String rightTask) {
    for (JsonNode value : catalog.path("correspondences")) {
      if (leftTask.equals(value.path("leftTaskRef").asText())
          && rightTask.equals(value.path("rightTaskRef").asText())) {
        return value;
      }
    }
    return null;
  }
}
