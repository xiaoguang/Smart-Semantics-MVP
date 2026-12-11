package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;

class OntologyRuntimeFrozenProfileComparisonTest {
  private static final ObjectMapper JSON = new ObjectMapper();

  @Test
  void frozenProfileComparisonUsesSetMembersAndRejectsMalformedOrForeignValues() throws Exception {
    Method matches = OntologyRuntimeCodec.class.getMethod(
        "matchesFrozenProfile", com.fasterxml.jackson.databind.JsonNode.class, OntologyProfile.class);
    // These are actual fields from the saved SOURCE profile, using two of its excluded-method keys.
    OntologyProfile expected = new OntologyProfile(
        new LinkedHashSet<>(List.of(
            "method:82ba38304ba28ab4eab8b0676077f5c6f4f3b5e5cec5f4f7ea85b5928532e835",
            "method:9a1c2976318fef33caaea5431eb1f58be33f1d9450d9b5f566adc80c55e4e923")),
        true,
        Set.of(),
        1,
        20,
        10,
        20,
        10_000_000,
        1_000_000,
        new LinkedHashSet<>(List.of("/mappers/", "/service/")));
    ObjectNode frozen = JSON.valueToTree(expected);

    ObjectNode reordered = frozen.deepCopy();
    reverseArray(reordered, "excludedMethodKeys");
    assertThat(matches(matches, reordered, expected))
        .as("frozen collection order does not change the typed profile")
        .isTrue();

    ObjectNode duplicate = frozen.deepCopy();
    ((ArrayNode) duplicate.path("excludedMethodKeys")).add("api.Customer#load");
    assertRejected(matches, duplicate, expected);

    ObjectNode foreignMember = frozen.deepCopy();
    ((ArrayNode) foreignMember.path("excludedMethodKeys")).add("api.Other#delete");
    assertRejected(matches, foreignMember, expected);

    ObjectNode wrongType = frozen.deepCopy();
    wrongType.put("excludeConstructors", "true");
    assertRejected(matches, wrongType, expected);

    ObjectNode missingField = frozen.deepCopy();
    missingField.remove("excludedPathFragments");
    assertRejected(matches, missingField, expected);
  }

  private static void reverseArray(ObjectNode object, String field) {
    ArrayNode array = (ArrayNode) object.path(field);
    List<com.fasterxml.jackson.databind.JsonNode> reversed = new java.util.ArrayList<>();
    array.forEach(value -> reversed.add(value.deepCopy()));
    java.util.Collections.reverse(reversed);
    array.removeAll();
    reversed.forEach(array::add);
  }

  private static boolean matches(Method method, ObjectNode frozen, OntologyProfile expected)
      throws Exception {
    try {
      return (Boolean) method.invoke(null, frozen, expected);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError("frozen profile comparison failed unexpectedly", failure.getCause());
    }
  }

  private static void assertRejected(Method method, ObjectNode frozen, OntologyProfile expected)
      throws Exception {
    try {
      assertThat(matches(method, frozen, expected)).isFalse();
    } catch (IllegalArgumentException invalid) {
      // Malformed frozen profiles may be rejected before a typed value can be compared.
    }
  }
}
