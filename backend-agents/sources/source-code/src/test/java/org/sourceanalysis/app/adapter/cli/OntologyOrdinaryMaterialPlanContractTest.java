package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Actual private plan parser; its fixture is a saved canonical declaration, never executed. */
class OntologyOrdinaryMaterialPlanContractTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String MODE = "saved-model-with-native-record-refs";

  @Test
  void originalCanonicalAllRecordPlanStillParsesWithoutTheNewSelection() throws Throwable {
    ObjectNode original = original();
    assertThat(original.has("ordinaryInputRepresentation")).isFalse();
    assertThat(parse(original)).isNotNull();
  }

  @Test
  void explicitSavedModelSelectionIsAcceptedByTheActualAllRecordPlanParser() throws Throwable {
    assertThat(parse(original().put("ordinaryInputRepresentation", MODE))).isNotNull();
  }

  @Test
  void generatedGroupSelectionRequiresCurrentMaterialAndExactlyOnePair() throws Throwable {
    ObjectNode group =
        original().put("ordinaryInputRepresentation", OntologyRefinementMaterial.SAVED_MODEL_WITH_ENDPOINT_DEFINITIONS)
            .put("selectedReviewGroupRef", "reading-claim-scope:" + "a".repeat(64));
    group.putObject("readingBudget").put("maxNewStarts", 2).put("maxConcurrency", 1);
    assertThat(parse(group)).isNotNull();
    for (int notOnePair : new int[] {1, 3}) {
      ObjectNode wrongBudget = group.deepCopy();
      ((ObjectNode) wrongBudget.path("readingBudget")).put("maxNewStarts", notOnePair);
      assertThatThrownBy(() -> parse(wrongBudget)).isInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode concurrent = group.deepCopy();
    ((ObjectNode) concurrent.path("readingBudget")).put("maxConcurrency", 2);
    assertThatThrownBy(() -> parse(concurrent)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> parse(group.deepCopy().put("selectedReviewGroupRef", "business name")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> parse(group.deepCopy().put("ordinaryInputRepresentation", MODE)))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode mixed = group.deepCopy();
    mixed.putArray("selectedRecordRefs").add("native-record:" + "a".repeat(64));
    assertThatThrownBy(() -> parse(mixed)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void nullUnknownOrWrongRouteCannotSelectTheNewMaterialContract() throws Exception {
    ObjectNode missingValue = original();
    missingValue.putNull("ordinaryInputRepresentation");
    assertThatThrownBy(() -> parse(missingValue)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> parse(original().put("ordinaryInputRepresentation", "unknown")))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongScope = original().put("ordinaryInputRepresentation", MODE);
    wrongScope.put("ordinaryReviewScope", "SELECTED_RECORDS");
    assertThatThrownBy(() -> parse(wrongScope)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongPhase = original().put("ordinaryInputRepresentation", MODE).put("reviewPhase", "CORRECT");
    assertThatThrownBy(() -> parse(wrongPhase)).isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode original() throws Exception {
    try (var input = OntologyOrdinaryMaterialPlanContractTest.class
        .getResourceAsStream("/org/sourceanalysis/app/adapter/cli/ordinary-material-plan.json")) {
      if (input == null) throw new AssertionError("saved canonical plan fixture missing");
      return (ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(input.readAllBytes()));
    }
  }

  private static Object parse(ObjectNode plan) throws Throwable {
    Class<?> type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$SeparatedBusinessPlan");
    var method = type.getDeclaredMethod("parse", Path.class, byte[].class);
    method.setAccessible(true);
    try {
      return method.invoke(null, Path.of("/not-executed/ordinary-material-plan.json"),
          JSON.encodeCanonical(plan).copyToByteArray());
    } catch (InvocationTargetException failure) {
      throw failure.getCause();
    }
  }
}
