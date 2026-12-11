package org.sourceanalysis.app.adapter.cli;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.runtime.OntologyUseExecutionContext;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;

/** A frozen execution binds an immutable shared graph without retaining a second graph tree. */
class OntologySharedBodyFrozenConfigurationTest {
  @TempDir Path journal;

  @org.junit.jupiter.api.BeforeEach
  void usePhysicalJournalDirectory() throws Exception {
    journal = journal.toRealPath();
  }

  @Test
  void sharedSavedFrontendKeepsTheNewCampaignDispatchGate() throws Throwable {
    ObjectNode frozen = JsonNodeFactory.instance.objectNode().put("schemaVersion",
        "ontology-execution-scoped-use-readings-with-shared-source-bodies");
    frozen.putObject("normalizedConfig").putObject("ontology").putObject("savedFrontendEvidence");
    assertThrows(IllegalArgumentException.class, () -> call("requireNativeDispatchCampaign",
        new Class<?>[] {ObjectNode.class}, frozen));
    ((ObjectNode) frozen.at("/normalizedConfig/ontology")).remove("savedFrontendEvidence");
    assertDoesNotThrow(() -> call("requireNativeDispatchCampaign", new Class<?>[] {ObjectNode.class}, frozen));
  }

  @Test
  void executorBindsSharedReferenceToTheVerifiedPublicationManifestAndPhysicalFile() throws Throwable {
    UseTaskManifest manifest = fixture();
    ObjectNode reference = (ObjectNode) call("writeSharedUseManifest",
        new Class<?>[] {Path.class, UseTaskManifest.class}, journal, manifest);
    Method checked = PersistedOntologyRunExecutor.class.getDeclaredMethod(
        "verifySharedFrozenManifestReference", Path.class, ObjectNode.class, UseTaskManifest.class);
    checked.setAccessible(true);
    assertEquals(manifest.canonicalSha256(), checked.invoke(null, journal, reference, manifest));
    ObjectNode changed = reference.deepCopy().put("logicalSha256", "0".repeat(64));
    assertThrows(InvocationTargetException.class, () -> checked.invoke(null, journal, changed, manifest));
    Path file = journal.resolve("ontology-configurations").resolve(
        reference.path("storageSha256").asText() + ".use-task-manifest.json");
    Files.writeString(file, "{}");
    assertThrows(InvocationTargetException.class, () -> checked.invoke(null, journal, reference, manifest));
  }

  @Test
  void selectingOwnedSharedTasksDoesNotExpandRecipesAndStillRejectsForgedTasks() throws Throwable {
    UseTaskManifest manifest = fixture();
    Method checked = OntologyUseExecutionContext.class.getDeclaredMethod(
        "checkedSelection", Collection.class, UseTaskManifest.class);
    checked.setAccessible(true);
    assertEquals(manifest.tasks(), checked.invoke(null, manifest.tasks(), manifest));
    Method expansions = UseTaskManifest.class.getDeclaredMethod("recipeExpansionCount");
    expansions.setAccessible(true);
    assertEquals(0L, ((Number) expansions.invoke(manifest)).longValue());
    var actual = manifest.tasks().get(0);
    var forged = new UseTaskManifest.Task(actual.taskRef(), actual.kind(), actual.entryIds(),
        actual.useRefs(), actual.dependencyTaskRefs(), JsonNodeFactory.instance.objectNode());
    InvocationTargetException failure = assertThrows(InvocationTargetException.class,
        () -> checked.invoke(null, List.of(forged), manifest));
    assertInstanceOf(IllegalArgumentException.class, failure.getCause());
  }

  @Test
  void persistsExactSharedGraphReferenceAndReopensLogicalIdentityWithoutExpandedRecipe() throws Throwable {
    UseTaskManifest manifest = fixture();
    ObjectNode reference = (ObjectNode) call("writeSharedUseManifest",
        new Class<?>[] {Path.class, UseTaskManifest.class}, journal, manifest);
    assertEquals("ontology-use-shared-manifest-reference", reference.path("schemaVersion").asText());
    assertFalse(reference.has("tasks"));
    assertFalse(reference.has("sharedBodies"));
    UseTaskManifest reopened = (UseTaskManifest) call("readSharedUseManifest",
        new Class<?>[] {Path.class, ObjectNode.class}, journal, reference);
    assertEquals(manifest.canonicalSha256(), reopened.canonicalSha256());
    assertEquals(manifest.fingerprint(), reopened.fingerprint());
    assertEquals(manifest.tasks().stream().map(UseTaskManifest.Task::taskRef).toList(),
        reopened.tasks().stream().map(UseTaskManifest.Task::taskRef).toList());
    Method expansions = UseTaskManifest.class.getDeclaredMethod("recipeExpansionCount");
    expansions.setAccessible(true);
    assertEquals(0L, ((Number) expansions.invoke(reopened)).longValue());
    assertEquals(reference, call("writeSharedUseManifest",
        new Class<?>[] {Path.class, UseTaskManifest.class}, journal, manifest));
  }

  @Test
  void rejectsWrongLogicalSourceMissingFileAndByteDrift() throws Throwable {
    ObjectNode reference = (ObjectNode) call("writeSharedUseManifest",
        new Class<?>[] {Path.class, UseTaskManifest.class}, journal, fixture());
    for (String field : List.of("sourceKey", "logicalSha256", "materialFingerprint")) {
      ObjectNode changed = reference.deepCopy();
      changed.put(field, field.equals("sourceKey") ? "other-source" : "0".repeat(64));
      assertThrows(IllegalArgumentException.class, () -> call("readSharedUseManifest",
          new Class<?>[] {Path.class, ObjectNode.class}, journal, changed));
    }
    ObjectNode extra = reference.deepCopy().put("path", "/arbitrary/path");
    assertThrows(IllegalArgumentException.class, () -> call("readSharedUseManifest",
        new Class<?>[] {Path.class, ObjectNode.class}, journal, extra));
    Path file = journal.resolve("ontology-configurations").resolve(
        reference.path("storageSha256").asText() + ".use-task-manifest.json");
    byte[] bytes = Files.readAllBytes(file);
    Files.write(file, new byte[] {'{', '}'});
    assertThrows(IllegalArgumentException.class, () -> call("readSharedUseManifest",
        new Class<?>[] {Path.class, ObjectNode.class}, journal, reference));
    Files.write(file, bytes);
    Files.delete(file);
    assertThrows(IllegalArgumentException.class, () -> call("readSharedUseManifest",
        new Class<?>[] {Path.class, ObjectNode.class}, journal, reference));
  }

  private static UseTaskManifest fixture() throws Throwable {
    var json = JsonNodeFactory.instance;
    var tasks = new ArrayList<UseTaskManifest.Task>();
    Method taskRef = UseTaskManifest.class.getDeclaredMethod("taskRefFor", String.class,
        OntologyUseKind.class, List.class, List.class, ObjectNode.class);
    taskRef.setAccessible(true);
    for (int i = 0; i < 3; i++) {
      ObjectNode recipe = json.objectNode().put("kindVariant", "fixture");
      recipe.putObject("sourceSet").putArray("bodies").addObject()
          .put("bodyRef", "shared-body").put("language", "JAVA")
          .put("text", "unchanged complete source body".repeat(1000));
      List<String> entries = List.of("entry-" + i), uses = List.of("use-" + i);
      String ref = (String) taskRef.invoke(null, "source-key", OntologyUseKind.LOCAL, entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
    }
    var constructor = UseTaskManifest.class.getDeclaredConstructor(String.class, String.class,
        String.class, List.class, Map.class, Map.class);
    constructor.setAccessible(true);
    UseTaskManifest value = constructor.newInstance("source-key", "a".repeat(64),
        "b".repeat(64), tasks, Map.of(), Map.of());
    return (UseTaskManifest) UseTaskManifest.class.getMethod("asSharedSourceBodies").invoke(value);
  }

  private static Object call(String name, Class<?>[] types, Object... arguments) throws Throwable {
    try {
      Method method = OntologyConfiguredRuntime.class.getDeclaredMethod(name, types);
      method.setAccessible(true);
      return method.invoke(null, arguments);
    } catch (InvocationTargetException failure) {
      throw failure.getCause();
    } catch (NoSuchMethodException absent) {
      throw new AssertionError("missing frozen shared-manifest handoff: " + name, absent);
    }
  }
}
