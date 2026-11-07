package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;

class OntologyCatalogConsolidatorTest {
  @TempDir Path journal;

  @Test
  void sameLocalIdFromDifferentTasksDoesNotImplicitlyMerge() {
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command
        .response(OntologyT08T09Fixture.response("S1", "use-S1", "E1", "订单"))
        .response(OntologyT08T09Fixture.response("S2", "use-S2", "E1", "订单"));
    var executor =
        new OntologyTaskExecutor(
            OntologyT08T09Fixture.fullConfig(
                journal, command, OntologyT08T09Fixture.runId("catalog-no-heuristic"), null));
    OntologyRoundResultSet singles =
        executor.execute(
            List.of(
                OntologyT08T09Fixture.single("S1", "E1", "订单"),
                OntologyT08T09Fixture.single("S2", "E1", "订单")),
            "ontologySingleEntry");

    JsonNode catalog =
        new OntologyCatalogConsolidator()
            .consolidate(singles, new OntologyRoundResultSet(List.of()));

    assertThat(catalog.findValuesAsText("taskRef")).contains("S1", "S2");
    assertThat(stableCatalogIds(catalog)).hasSize(2);
  }

  @Test
  void onlyUnconditionalSameBusinessTypeCorrespondenceReconcilesTypes() {
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command
        .response(OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"))
        .response(OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"))
        .response(
            OntologyT08T09Fixture.pairResponse(
                "P1",
                FirstRoundInputs.pair(
                    OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"),
                    OntologyT03T04T05Fixture.validation("S1"),
                    OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"),
                    OntologyT03T04T05Fixture.validation("S2")),
                false,
                "SAME_BUSINESS_TYPE"));
    var executor =
        new OntologyTaskExecutor(
            OntologyT08T09Fixture.fullConfig(
                journal, command, OntologyT08T09Fixture.runId("catalog-reconcile"), null));
    var firstRound =
        FirstRoundInputs.pair(
            OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"),
            OntologyT03T04T05Fixture.validation("S1"),
            OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"),
            OntologyT03T04T05Fixture.validation("S2"));
    OntologyRoundResultSet singles =
        executor.execute(
            List.of(
                OntologyT08T09Fixture.single("S1", "E1", "Order"),
                OntologyT08T09Fixture.single("S2", "E1", "Order")),
            "ontologySingleEntry");
    OntologyRoundResultSet pairs =
        executor.execute(
            List.of(OntologyT08T09Fixture.pair("P1", firstRound, false, "SAME_BUSINESS_TYPE")),
            "ontologyEntryPair");

    JsonNode catalog = new OntologyCatalogConsolidator().consolidate(singles, pairs);

    assertThat(catalog.findValuesAsText("decision")).contains("SAME_BUSINESS_TYPE");
    assertThat(stableCatalogIds(catalog)).hasSize(1);
  }

  @Test
  void conditionalCorrespondenceDoesNotInferAnUnconditionalReconciliation() {
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command
        .response(OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"))
        .response(OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"))
        .response(
            OntologyT08T09Fixture.pairResponse(
                "P1",
                FirstRoundInputs.pair(
                    OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"),
                    OntologyT03T04T05Fixture.validation("S1"),
                    OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"),
                    OntologyT03T04T05Fixture.validation("S2")),
                true,
                "SAME_BUSINESS_TYPE"));
    var executor =
        new OntologyTaskExecutor(
            OntologyT08T09Fixture.fullConfig(
                journal, command, OntologyT08T09Fixture.runId("catalog-conditional"), null));
    var firstRound =
        FirstRoundInputs.pair(
            OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"),
            OntologyT03T04T05Fixture.validation("S1"),
            OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"),
            OntologyT03T04T05Fixture.validation("S2"));
    OntologyRoundResultSet singles =
        executor.execute(
            List.of(
                OntologyT08T09Fixture.single("S1", "E1", "Order"),
                OntologyT08T09Fixture.single("S2", "E1", "Order")),
            "ontologySingleEntry");
    OntologyRoundResultSet pairs =
        executor.execute(
            List.of(OntologyT08T09Fixture.pair("P1", firstRound, true, "SAME_BUSINESS_TYPE")),
            "ontologyEntryPair");

    JsonNode catalog = new OntologyCatalogConsolidator().consolidate(singles, pairs);

    assertThat(catalog.findValuesAsText("decision")).contains("SAME_BUSINESS_TYPE");
    assertThat(stableCatalogIds(catalog)).hasSize(2);
  }

  private static Set<String> stableCatalogIds(JsonNode root) {
    Set<String> ids = new HashSet<>();
    collect(root, ids);
    return ids;
  }

  private static void collect(JsonNode node, Set<String> ids) {
    if (node.isObject()) {
      node.fields()
          .forEachRemaining(
              entry -> {
                if (entry.getKey().equals("catalogId")
                    || entry.getKey().equals("catalogID")
                    || entry.getKey().equals("stableCatalogId")) {
                  if (entry.getValue().isTextual()) ids.add(entry.getValue().textValue());
                }
                collect(entry.getValue(), ids);
              });
    } else if (node.isArray()) {
      node.forEach(value -> collect(value, ids));
    }
  }
}
