package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** CLI contract for the isolated source-selection reading mode. */
class OntologyConfiguredRuntimeSourceSelectionGoalTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String REFERENCE_TASK =
      "ontology-use-reference-0b455a7f9f35185c1af34c75bac073bcce98252b9c583def15150dea42d5f61e";
  private static final String BUSINESS_TASK =
      "ontology-use-business_binding-0011db4453e52ee92c881fbbb2e1dd0fceb8c0d32123729302f977b0b74d66ef";

  @Test
  void parsesMixedCatalogSourceSelectionGoalWithoutReadingKind() throws Exception {
    Path goalPath =
        Path.of(".workspace/current-business-e2e-closeout-20261115/source-selection-goal.json")
            .toAbsolutePath();
    assertThat(Files.isRegularFile(goalPath)).isTrue();
    JsonNode goal = JSON.readTree(Files.readAllBytes(goalPath));
    List<String> expectedPrerequisites =
        List.of(
            goal.path("original").path("runId").asText(),
            goal.path("priorReading").path("runId").asText()).stream().sorted().toList();
    List<String> affected = List.of(REFERENCE_TASK, BUSINESS_TASK).stream().sorted().toList();

    Object parsed =
        parseStart(
            List.of(
                "--target", "ontology-catalog",
                "--scope", "frontend-registered",
                "--max-starts", "800",
                "--affected-task-ref", REFERENCE_TASK,
                "--affected-task-ref", BUSINESS_TASK,
                "--prerequisite-run", expectedPrerequisites.get(0),
                "--prerequisite-run", expectedPrerequisites.get(1),
                "--source-selection-reading", goalPath.toString()));

    assertThat(member(parsed, "target").toString()).isEqualTo("CATALOG");
    assertThat(member(parsed, "scoped")).isEqualTo(true);
    assertThat(member(parsed, "maxStarts")).isEqualTo(800);
    assertThat(member(parsed, "readingKind")).isNull();
    assertThat(member(parsed, "affectedTaskRefs")).isEqualTo(affected);
    assertThat(member(parsed, "prerequisiteRunIds").toString())
        .contains(expectedPrerequisites.get(0), expectedPrerequisites.get(1));
    assertThat(member(parsed, "sourceSelectionGoal")).isEqualTo(goalPath);
    assertThat(member(parsed, "nativeCorrectionGoal")).isNull();
  }

  @Test
  void sourceSelectionGoalRejectsOrdinaryReadingKindAndNativeGoalCombination() throws Exception {
    Path goalPath =
        Path.of(".workspace/current-business-e2e-closeout-20261115/source-selection-goal.json")
            .toAbsolutePath();
    JsonNode goal = JSON.readTree(Files.readAllBytes(goalPath));
    List<String> prerequisites =
        List.of(
            goal.path("original").path("runId").asText(),
            goal.path("priorReading").path("runId").asText());
    List<String> common =
        List.of(
            "--target", "ontology-catalog",
            "--scope", "frontend-registered",
            "--max-starts", "800",
            "--affected-task-ref", REFERENCE_TASK,
            "--affected-task-ref", BUSINESS_TASK,
            "--prerequisite-run", prerequisites.get(0),
            "--prerequisite-run", prerequisites.get(1),
            "--source-selection-reading", goalPath.toString());

    List<String> ordinaryReading = new ArrayList<>(common);
    ordinaryReading.addAll(List.of("--reading-kind", "reference"));
    assertThatThrownBy(() -> parseStart(ordinaryReading))
        .isInstanceOf(IllegalArgumentException.class);

    List<String> nativeCorrection = new ArrayList<>(common);
    nativeCorrection.addAll(List.of("--native-correction-goal", goalPath.toString()));
    assertThatThrownBy(() -> parseStart(nativeCorrection))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Object parseStart(List<String> options) throws Exception {
    Class<?> arguments = Class.forName(OntologyConfiguredRuntime.class.getName() + "$Arguments");
    Method parse = arguments.getDeclaredMethod("parse", String.class, List.class);
    parse.setAccessible(true);
    try {
      return parse.invoke(null, "start", options);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception exception) throw exception;
      throw failure;
    }
  }

  private static Object member(Object value, String name) throws Exception {
    Method accessor = value.getClass().getDeclaredMethod(name);
    accessor.setAccessible(true);
    return accessor.invoke(value);
  }
}
