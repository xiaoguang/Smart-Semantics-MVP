package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RED contract for reusing already-canonical source-material component bytes. */
class OntologyRefinementDigestReuseTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @Test
  void byteArrayHelperPreservesLegacyDigestAndDoesNotMutateInputs() throws Exception {
    Method helper =
        Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime")
            .getDeclaredMethod("sourceMaterialSha256", byte[].class, byte[].class);
    assertThat(Modifier.isPrivate(helper.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(helper.getModifiers())).isTrue();
    helper.setAccessible(true);

    for (Fixture fixture : fixtures()) {
      byte[] inputBytes = CODEC.encodeCanonical(fixture.input()).copyToByteArray();
      byte[] planBytes = CODEC.encodeCanonical(fixture.plan()).copyToByteArray();
      byte[] originalInputBytes = inputBytes.clone();
      byte[] originalPlanBytes = planBytes.clone();

      String actual = invoke(helper, inputBytes, planBytes);
      assertThat(actual)
          .as(fixture.name())
          .isEqualTo(legacyDigest(fixture.input(), fixture.plan()));
      assertThat(inputBytes).as(fixture.name()).containsExactly(originalInputBytes);
      assertThat(planBytes).as(fixture.name()).containsExactly(originalPlanBytes);

      ObjectNode changedInput = fixture.input().deepCopy();
      changedInput.put("changedInput", true);
      String changedInputDigest =
          invoke(helper, CODEC.encodeCanonical(changedInput).copyToByteArray(), planBytes);
      assertThat(changedInputDigest).as(fixture.name()).isNotEqualTo(actual);
      assertThat(planBytes).as(fixture.name()).containsExactly(originalPlanBytes);

      ObjectNode changedPlan = fixture.plan().deepCopy();
      changedPlan.put("changedPlan", true);
      String changedPlanDigest =
          invoke(helper, inputBytes, CODEC.encodeCanonical(changedPlan).copyToByteArray());
      assertThat(changedPlanDigest).as(fixture.name()).isNotEqualTo(actual);
      assertThat(inputBytes).as(fixture.name()).containsExactly(originalInputBytes);
    }
  }

  private static String invoke(Method helper, byte[] inputBytes, byte[] planBytes)
      throws Exception {
    return (String) helper.invoke(null, inputBytes, planBytes);
  }

  private static String legacyDigest(ObjectNode input, ObjectNode plan) {
    ObjectNode wrapper = JsonNodeFactory.instance.objectNode();
    wrapper.set("input", input.deepCopy());
    wrapper.set("plan", plan.deepCopy());
    return sha256(CODEC.encodeCanonical(wrapper).copyToByteArray());
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException exception) {
      throw new AssertionError("SHA-256 must be available", exception);
    }
  }

  private static List<Fixture> fixtures() {
    ObjectNode textInput = JsonNodeFactory.instance.objectNode();
    textInput.put("description", "中文 \"quoted\"\r\nnext line");
    textInput.put("emptyText", "");
    textInput.putNull("nullable");
    ObjectNode textPlan = JsonNodeFactory.instance.objectNode();
    textPlan.put("label", "计划 \"quoted\"\r\n下一行");
    textPlan.put("enabled", true);

    ObjectNode nestedInput = JsonNodeFactory.instance.objectNode();
    ArrayNode items = nestedInput.putArray("items");
    items.addObject().put("id", 1).putArray("tags").add("甲").add("乙");
    items.addObject().put("id", 2).put("active", false);
    ObjectNode nestedPlan = JsonNodeFactory.instance.objectNode();
    nestedPlan.putObject("limits").put("maximum", 3).put("minimum", 0);
    nestedPlan
        .putArray("stages")
        .addObject()
        .put("name", "one")
        .putArray("steps")
        .add("read");

    ObjectNode emptyInput = JsonNodeFactory.instance.objectNode();
    emptyInput.putObject("emptyObject");
    emptyInput.putArray("emptyArray");
    emptyInput.putNull("nullValue");
    ObjectNode emptyPlan = JsonNodeFactory.instance.objectNode();
    emptyPlan.putArray("values");
    emptyPlan.putObject("options");
    emptyPlan.putNull("disabledReason");

    return List.of(
        new Fixture("unicode quotes and CRLF", textInput, textPlan),
        new Fixture("nested arrays and objects", nestedInput, nestedPlan),
        new Fixture("empty and null JSON values", emptyInput, emptyPlan));
  }

  private record Fixture(String name, ObjectNode input, ObjectNode plan) {}
}
