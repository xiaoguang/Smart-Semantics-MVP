package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Direct strict-read contracts for the native P03 use-task manifest boundary. */
class OntologyUseManifestReadContractTest {

  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final int MEMORY_TASK_COUNT = 128;
  private static final int MEMORY_RECIPE_CHARS = 65_536;

  @Test
  void canonicalBytesAndDerivedIdentitiesMatchIndependentCodecForClosedV1WireValues() {
    UseTaskManifest manifest = wireValueManifest();
    ObjectNode persisted = manifest.toJson();
    ObjectNode unsigned = persisted.deepCopy();
    unsigned.remove("integritySha256");

    ImmutableBytes expectedFingerprintInput = CODEC.encodeCanonical(unsigned);
    ImmutableBytes expectedCanonical = CODEC.encodeCanonical(persisted);

    assertThat(manifest.canonicalJson()).isEqualTo(expectedCanonical);
    assertThat(manifest.fingerprint()).isEqualTo(UseTaskManifest.sha256(expectedFingerprintInput));
    assertThat(manifest.canonicalSha256()).isEqualTo(UseTaskManifest.sha256(expectedCanonical));
    assertThat(UseTaskManifest.reopen(expectedCanonical).toJson()).isEqualTo(persisted);
    assertThat(UseTaskManifest.reopen(persisted).canonicalJson()).isEqualTo(expectedCanonical);
    assertThat(manifest.expandSelection(List.of("旧单例-换行\n\\"), List.of("旧成对-é")))
        .extracting(UseTaskManifest.Task::kind)
        .containsExactlyInAnyOrder(
            OntologyUseKind.LOCAL,
            OntologyUseKind.REFERENCE,
            OntologyUseKind.COMPUTATION,
            OntologyUseKind.BUSINESS_BINDING);
  }

  @Test
  void constructorStaysWithinBoundedFreshJvmHeapWithoutFullManifestStringMaterialization()
      throws Exception {
    String testClasspath = System.getProperty("surefire.test.class.path");
    assertThat(testClasspath).as("Surefire must provide the actual test classpath").isNotBlank();

    Process child =
        new ProcessBuilder(
                javaExecutable(),
                "-Xmx64m",
                "-Dfile.encoding=UTF-8",
                "-cp",
                testClasspath,
                ManifestMemoryChild.class.getName())
            .redirectErrorStream(true)
            .start();
    boolean completed = child.waitFor(45, TimeUnit.SECONDS);
    if (!completed) {
      child.destroyForcibly();
      child.waitFor(5, TimeUnit.SECONDS);
    }
    String receipt = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

    assertThat(completed).as("bounded manifest child receipt: %s", receipt).isTrue();
    assertThat(child.exitValue()).as("bounded manifest child receipt: %s", receipt).isZero();
    assertThat(receipt)
        .contains(
            "taskCount=" + MEMORY_TASK_COUNT,
            "fingerprintLength=64",
            "canonicalShaLength=64",
            "recipeChars=" + MEMORY_RECIPE_CHARS);
  }

  @Test
  void reopensCanonicalObjectWithoutAliasingGraphViewsAndKeepsRawRoundTripStable() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(fixture);
    ObjectNode originalObject = planned.toJson();

    UseTaskManifest reopened = UseTaskManifest.reopen(originalObject);
    ObjectNode expectedObject = planned.toJson();
    ImmutableBytes expectedCanonical = planned.canonicalJson();
    String expectedFingerprint = planned.fingerprint();
    String expectedCanonicalSha = planned.canonicalSha256();

    assertThat(reopened.toJson()).isEqualTo(expectedObject);
    assertThat(reopened.fingerprint()).isEqualTo(expectedFingerprint);
    assertThat(reopened.canonicalSha256()).isEqualTo(expectedCanonicalSha);
    assertThat(reopened.canonicalJson()).isEqualTo(expectedCanonical);

    originalObject.put("sourceKey", "caller-mutated-source");
    reopened.tasks().get(0).recipe().put("callerMutation", true);
    reopened.toJson().put("sourceKey", "caller-mutated-view");

    assertThat(reopened.toJson()).isEqualTo(expectedObject);
    assertThat(reopened.canonicalJson()).isEqualTo(expectedCanonical);
    assertThat(reopened.fingerprint()).isEqualTo(expectedFingerprint);
    assertThat(reopened.canonicalSha256()).isEqualTo(expectedCanonicalSha);
    assertThat(UseTaskManifest.reopen(expectedCanonical).canonicalJson())
        .isEqualTo(expectedCanonical);
  }

  @Test
  void strictObjectReopenRejectsUnknownVersionDerivedCountAndIntegrityChanges() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(fixture);

    ObjectNode unknownField = planned.toJson();
    unknownField.put("unexpectedRootField", true);
    assertObjectRejected(unknownField);

    ObjectNode wrongVersion = planned.toJson();
    wrongVersion.put(
        "schemaVersion", wrongVersion.path("schemaVersion").asText() + "-wrong-version");
    assertObjectRejected(wrongVersion);

    ObjectNode wrongCount = planned.toJson();
    wrongCount.put("taskCount", wrongCount.path("taskCount").asInt() + 1);
    assertObjectRejected(wrongCount);

    ObjectNode wrongIntegrity = planned.toJson();
    wrongIntegrity.put("integritySha256", "0");
    assertObjectRejected(wrongIntegrity);
  }

  @Test
  void objectReopenRejectsReversedTaskWireOrderWithOriginalCountsAndIntegrity() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(fixture);
    ObjectNode original = planned.toJson();
    ObjectNode reordered = original.deepCopy();

    ArrayNode tasks = (ArrayNode) reordered.get("tasks");
    assertThat(tasks).hasSizeGreaterThan(1);
    reverse(tasks);
    assertOriginalCountsAndIntegrity(original, reordered);

    assertObjectRejected(reordered);
  }

  @Test
  void objectReopenRejectsReversedSupportedTaskRefArraysWithOriginalCountsAndIntegrity() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(fixture);
    ObjectNode source = planned.toJson();
    List<String> supportedFields = supportedTaskArrayFields(source);

    // p03Scoped is one-entry material; only arrays with an actually supported multi-value shape
    // participate. Do not fabricate dependencyTaskRefs when this fixture does not provide it.
    assertThat(supportedFields).contains("useRefs");
    for (String field : supportedFields) {
      ObjectNode reordered = source.deepCopy();
      assertThat(reverseFirstTaskArray(reordered, field)).isTrue();
      assertOriginalCountsAndIntegrity(source, reordered);

      assertThatThrownBy(() -> UseTaskManifest.reopen(reordered))
          .as("reversed object-decoded task array: %s", field)
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void objectReopenRejectsReversedExpansionTaskRefsWithOriginalCountsAndIntegrity() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(fixture);
    ObjectNode source = planned.toJson();
    List<String> supportedExpansions = supportedExpansionArrays(source);

    assertThat(supportedExpansions).contains("singleTaskExpansions");
    for (String field : supportedExpansions) {
      ObjectNode reordered = source.deepCopy();
      assertThat(reverseFirstExpansionTaskRefs(reordered, field)).isTrue();
      assertOriginalCountsAndIntegrity(source, reordered);

      assertThatThrownBy(() -> UseTaskManifest.reopen(reordered))
          .as("reversed old expansion taskRefs: %s", field)
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void rawReopenRetainsStrictCanonicalTransportRejection() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(fixture);
    String canonical = utf8(planned.canonicalJson());
    ObjectNode persisted = planned.toJson();

    List<ImmutableBytes> rejectedTransport =
        List.of(
            bytes(" " + canonical),
            bytes("\n" + canonical),
            alternateRootOrder(persisted),
            bytes(
                "{\"schemaVersion\":"
                    + persisted.path("schemaVersion")
                    + ","
                    + canonical.substring(1)),
            bytes(canonical + "{}"));

    for (ImmutableBytes transport : rejectedTransport) {
      assertThatThrownBy(() -> UseTaskManifest.reopen(transport))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static void assertObjectRejected(ObjectNode value) {
    assertThatThrownBy(() -> UseTaskManifest.reopen(value))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void assertOriginalCountsAndIntegrity(ObjectNode original, ObjectNode reordered) {
    for (String field :
        List.of(
            "taskCount",
            "dependencyEdgeCount",
            "computationReuseCount",
            "gapCount",
            "integritySha256")) {
      assertThat(reordered.path(field))
          .as("preserved manifest field: %s", field)
          .isEqualTo(original.path(field));
    }
  }

  private static List<String> supportedTaskArrayFields(ObjectNode manifest) {
    List<String> supported = new ArrayList<>();
    for (String field : List.of("entryIds", "useRefs", "dependencyTaskRefs")) {
      ObjectNode copy = manifest.deepCopy();
      if (reverseFirstTaskArray(copy, field)) supported.add(field);
    }
    return supported;
  }

  private static List<String> supportedExpansionArrays(ObjectNode manifest) {
    List<String> supported = new ArrayList<>();
    for (String field : List.of("singleTaskExpansions", "pairTaskExpansions")) {
      ObjectNode copy = manifest.deepCopy();
      if (reverseFirstExpansionTaskRefs(copy, field)) supported.add(field);
    }
    return supported;
  }

  private static boolean reverseFirstTaskArray(ObjectNode manifest, String field) {
    JsonNode tasks = manifest.get("tasks");
    if (!(tasks instanceof ArrayNode)) return false;
    for (JsonNode task : tasks) {
      JsonNode values = task.get(field);
      if (values instanceof ArrayNode array && array.size() > 1) {
        reverse(array);
        return true;
      }
    }
    return false;
  }

  private static boolean reverseFirstExpansionTaskRefs(ObjectNode manifest, String field) {
    JsonNode rows = manifest.get(field);
    if (!(rows instanceof ArrayNode)) return false;
    for (JsonNode row : rows) {
      JsonNode values = row.get("taskRefs");
      if (values instanceof ArrayNode array && array.size() > 1) {
        reverse(array);
        return true;
      }
    }
    return false;
  }

  private static void reverse(ArrayNode values) {
    List<JsonNode> copy = new ArrayList<>();
    values.forEach(value -> copy.add(value.deepCopy()));
    values.removeAll();
    for (int index = copy.size() - 1; index >= 0; index--) values.add(copy.get(index));
  }

  private static ImmutableBytes alternateRootOrder(ObjectNode value) {
    List<String> names = new ArrayList<>();
    value.fieldNames().forEachRemaining(names::add);
    ObjectNode reordered = value.deepCopy();
    reordered.removeAll();
    for (int index = names.size() - 1; index >= 0; index--) {
      String name = names.get(index);
      reordered.set(name, value.get(name).deepCopy());
    }
    return bytes(reordered.toString());
  }

  private static String utf8(ImmutableBytes bytes) {
    return new String(bytes.copyToByteArray(), StandardCharsets.UTF_8);
  }

  private static ImmutableBytes bytes(String value) {
    return ImmutableBytes.copyOf(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String javaExecutable() {
    return java.nio.file.Path.of(System.getProperty("java.home"), "bin", "java").toString();
  }

  private static UseTaskManifest wireValueManifest() {
    String sourceKey = "源\n\\\"-é";
    ObjectNode localRecipe = wireRecipe("局部");
    String localRef =
        UseTaskManifest.taskRefFor(
            sourceKey,
            OntologyUseKind.LOCAL,
            List.of("入口-α"),
            List.of("用途\n\\"),
            localRecipe);
    ObjectNode referenceRecipe = wireRecipe("引用");
    String referenceRef =
        UseTaskManifest.taskRefFor(
            sourceKey,
            OntologyUseKind.REFERENCE,
            List.of("入口-β"),
            List.of("用途-引用"),
            referenceRecipe);
    ObjectNode computationRecipe = wireRecipe("计算");
    computationRecipe.put("sharedScopeCount", 2);
    String computationRef =
        UseTaskManifest.taskRefFor(
            sourceKey,
            OntologyUseKind.COMPUTATION,
            List.of("入口-γ"),
            List.of("用途-计算"),
            computationRecipe);
    ObjectNode bindingRecipe = wireRecipe("业务绑定");
    String bindingRef =
        UseTaskManifest.taskRefFor(
            sourceKey,
            OntologyUseKind.BUSINESS_BINDING,
            List.of("入口-δ"),
            List.of("用途-业务"),
            bindingRecipe);

    return new UseTaskManifest(
        sourceKey,
        "a".repeat(64),
        "b".repeat(64),
        List.of(
            new UseTaskManifest.Task(
                localRef,
                OntologyUseKind.LOCAL,
                List.of("入口-α"),
                List.of("用途\n\\"),
                List.of(),
                localRecipe),
            new UseTaskManifest.Task(
                referenceRef,
                OntologyUseKind.REFERENCE,
                List.of("入口-β"),
                List.of("用途-引用"),
                List.of(localRef),
                referenceRecipe),
            new UseTaskManifest.Task(
                computationRef,
                OntologyUseKind.COMPUTATION,
                List.of("入口-γ"),
                List.of("用途-计算"),
                List.of(referenceRef),
                computationRecipe),
            new UseTaskManifest.Task(
                bindingRef,
                OntologyUseKind.BUSINESS_BINDING,
                List.of("入口-δ"),
                List.of("用途-业务"),
                List.of(computationRef),
                bindingRecipe)),
        Map.of(
            "旧单例-换行\n\\", List.of(localRef, referenceRef),
            "旧单例-é", List.of(computationRef)),
        Map.of("旧成对-é", List.of(bindingRef)));
  }

  private static ObjectNode wireRecipe(String label) {
    ObjectNode recipe = JsonNodeFactory.instance.objectNode();
    recipe.put("键\n\\\"-é", label + "值\n\\\"\u0001");
    recipe.put("number", 123456789);
    recipe.put("negative", -7);
    recipe.putNull("空值");
    ArrayNode values = recipe.putArray("数组");
    values.add("换行\n反斜杠\\引号\"");
    values.add(true);
    values.add(0);
    values.addNull();
    ObjectNode nested = recipe.putObject("嵌套");
    nested.put("控制\u0002", "tab\treturn\r");
    return recipe;
  }

  private static UseTaskManifest memoryManifest() {
    String payload = "汉".repeat(MEMORY_RECIPE_CHARS);
    ObjectNode recipe = JsonNodeFactory.instance.objectNode();
    recipe.put("payload", payload);
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    for (int index = 0; index < MEMORY_TASK_COUNT; index++) {
      List<String> entryIds = List.of("entry-" + index);
      List<String> useRefs = List.of("use-" + index);
      String taskRef =
          UseTaskManifest.taskRefFor(
              "manifest-memory-regression", OntologyUseKind.LOCAL, entryIds, useRefs, recipe);
      tasks.add(
          new UseTaskManifest.Task(
              taskRef, OntologyUseKind.LOCAL, entryIds, useRefs, List.of(), recipe));
    }
    return new UseTaskManifest(
        "manifest-memory-regression", "c".repeat(64), "d".repeat(64), tasks, Map.of(), Map.of());
  }

  /**
   * Fresh-JVM entry point for the bounded constructor regression; it deliberately never reads
   * canonicalJson().
   */
  public static final class ManifestMemoryChild {
    public static void main(String[] args) {
      if (args.length != 0) throw new IllegalArgumentException("unexpected child arguments");
      UseTaskManifest manifest = memoryManifest();
      int fingerprintLength = manifest.fingerprint().length();
      int canonicalShaLength = manifest.canonicalSha256().length();
      int taskCount = manifest.tasks().size();
      if (fingerprintLength != 64 || canonicalShaLength != 64 || taskCount != MEMORY_TASK_COUNT) {
        throw new AssertionError("unexpected manifest receipt");
      }
      System.out.println(
          "taskCount="
              + taskCount
              + " fingerprintLength="
              + fingerprintLength
              + " canonicalShaLength="
              + canonicalShaLength
              + " recipeChars="
              + MEMORY_RECIPE_CHARS);
    }
  }
}
