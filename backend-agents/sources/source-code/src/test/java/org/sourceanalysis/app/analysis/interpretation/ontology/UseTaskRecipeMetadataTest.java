package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class UseTaskRecipeMetadataTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

  @Test
  void plannedSharedAndReopenedMetadataDoesNotExpandFullRecipes() {
    UseTaskManifest planned =
        OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped());
    assertThat(planned.tasks()).isNotEmpty();
    Map<String, ObjectNode> expected = fullRecipes(planned);
    ImmutableBytes logical = planned.canonicalJson();
    UseTaskManifest shared = planned.asSharedSourceBodies();
    ImmutableBytes physical = shared.storageCanonicalJson();
    UseTaskManifest reopenedShared = UseTaskManifest.reopen(physical);
    UseTaskManifest reopenedLegacy = UseTaskManifest.reopen(logical);

    for (UseTaskManifest manifest : List.of(planned, shared, reopenedShared, reopenedLegacy)) {
      assertThat(manifest.canonicalJson()).isEqualTo(logical);
      checkMetadata(manifest, expected);
      assertThat(manifest.canonicalJson()).isEqualTo(logical);
    }
    assertThat(reopenedShared.storageCanonicalJson()).isEqualTo(physical);
  }

  @Test
  void legacyMetadataPreservesUnknownValuesForMissingNullScalarAndOpaqueSourceSets() {
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    Map<String, ObjectNode> originals = new LinkedHashMap<>();
    for (int shape = 0; shape < 6; shape++) {
      ObjectNode recipe = JSON.objectNode().put("kindVariant", "LEGACY").put("shape", shape);
      recipe.putNull("explicitNull");
      recipe.put("largeNumber", new BigInteger("123456789012345678901234567890"));
      recipe.putArray("orderedDuplicates").add("x").add("x").addNull().add(7).add("y");
      ObjectNode unknown = recipe.putObject("unknownOuter");
      unknown.put("text", "original"); unknown.putArray("nested").add(3).add(3).addNull();
      if (shape == 1) recipe.putNull("sourceSet");
      if (shape == 2) recipe.put("sourceSet", "legacy scalar");
      if (shape == 3) recipe.putArray("sourceSet").add("legacy array").addNull();
      if (shape == 4) recipe.putObject("sourceSet").put("bodies", "legacy non-array");
      if (shape == 5) {
        ObjectNode source = recipe.putObject("sourceSet");
        source.putArray("bodies").addObject().put("bodyRef", "b").put("language", "java")
            .put("text", "source").put("unknown", true);
      }
      List<String> entries = List.of("entry-" + shape), uses = List.of("use-" + shape);
      String ref = UseTaskManifest.taskRefFor("source:fixture", OntologyUseKind.LOCAL, entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
      originals.put(ref, recipe.deepCopy());
    }
    UseTaskManifest legacy = new UseTaskManifest("source:fixture", "a".repeat(64), "b".repeat(64),
        tasks, Map.of(), Map.of());
    ImmutableBytes logical = legacy.canonicalJson();
    UseTaskManifest reopened = UseTaskManifest.reopen(logical);
    checkMetadata(legacy, originals);
    checkMetadata(reopened, originals);
    assertThat(reopened.canonicalJson()).isEqualTo(logical);
  }

  private static Map<String, ObjectNode> fullRecipes(UseTaskManifest manifest) {
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (UseTaskManifest.Task task : manifest.tasks()) result.put(task.taskRef(), task.recipe());
    return result;
  }

  private static void checkMetadata(UseTaskManifest manifest, Map<String, ObjectNode> originals) {
    long before = manifest.recipeExpansionCount();
    for (UseTaskManifest.Task task : manifest.tasks()) {
      ObjectNode full = originals.get(task.taskRef());
      assertThat(full).isNotNull();
      ObjectNode expected = full.deepCopy();
      expected.remove("sourceSet");
      ObjectNode actual = metadata(task);
      assertThat(actual).isEqualTo(expected);
      assertThat(actual.has("sourceSet")).isFalse();
      actual.put("injected", "caller mutation");
      if (actual.path("unknownOuter").isObject()) {
        ((ObjectNode) actual.path("unknownOuter")).put("text", "caller mutation");
        ((ArrayNode) actual.at("/unknownOuter/nested")).removeAll();
      }
      if (actual.path("orderedDuplicates").isArray()) {
        ((ArrayNode) actual.path("orderedDuplicates")).removeAll();
      }
      assertThat(metadata(task)).isEqualTo(expected);
    }
    assertThat(manifest.recipeExpansionCount()).isEqualTo(before);
    for (UseTaskManifest.Task task : manifest.tasks()) {
      assertThat(task.recipe()).isEqualTo(originals.get(task.taskRef()));
    }
  }

  private static ObjectNode metadata(UseTaskManifest.Task task) {
    try {
      var method = UseTaskManifest.Task.class.getMethod("recipeMetadata");
      Object result = method.invoke(task);
      if (!(result instanceof ObjectNode object)) {
        throw new AssertionError("recipeMetadata must return an ObjectNode");
      }
      return object;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("missing public recipeMetadata() without full recipe expansion", missing);
    } catch (IllegalAccessException failure) {
      throw new AssertionError("recipeMetadata() must be public", failure);
    } catch (InvocationTargetException failure) {
      throw new AssertionError("recipeMetadata() failed", failure.getCause());
    }
  }
}
