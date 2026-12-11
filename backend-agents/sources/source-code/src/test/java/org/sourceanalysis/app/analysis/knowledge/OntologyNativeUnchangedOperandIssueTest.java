package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.Test;

/** Pure diagnostic location tests; these values cannot issue a source or adoption capability. */
class OntologyNativeUnchangedOperandIssueTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;

  @Test void anUnchangedUniqueMeasureIsLocatedByItsActualIndex() throws Exception {
    ObjectNode before = value(), after = before.deepCopy().put("callState", "UNRESOLVED");
    for (String field : new String[] {"/expression/operands", "/expression/operands/1", "/expression/operands/1/ref"}) {
      assertThat(slot(before, after, before.deepCopy(), issue(field)))
          .isEqualTo("/expression/operands/1");
    }
    assertThat(after.path("expression")).isEqualTo(before.path("expression"));
  }

  @Test void anAmbiguousChangedOrOutOfRangeDiagnosticDoesNotGrantAPermission() {
    ObjectNode before = value();
    ObjectNode ambiguous = before.deepCopy();
    ((ObjectNode) ambiguous.at("/expression/operands/0")).put("kind", "MEASURE")
        .set("ref", before.at("/expression/operands/1/ref").deepCopy());
    assertThatThrownBy(() -> slot(ambiguous, ambiguous, ambiguous, issue("/expression/operands")))
        .isInstanceOf(IllegalArgumentException.class);
    for (String field : new String[] {"/expression/operator", "/expression/operands/0", "/expression/operands/9", "/formula/operands", "/valueSummary/state"}) {
      assertThatThrownBy(() -> slot(before, before, before, issue(field)))
          .as(field).isInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode changed = before.deepCopy();
    ((ObjectNode) changed.at("/expression/operands/1/ref")).put("path", "/ontology/measures/8");
    assertThatThrownBy(() -> slot(before, changed, before, issue("/expression/operands/1")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> slot(before, before, changed, issue("/expression/operands/1")))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode operatorChanged = before.deepCopy();
    ((ObjectNode) operatorChanged.path("expression")).put("operator", "SUM");
    assertThatThrownBy(() -> slot(before, before, operatorChanged, issue("/expression/operands")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode issue(String field) {
    return N.objectNode().put("fieldPath", field).put("problemCode", "BUSINESS_SUPPORT_INSUFFICIENT")
        .put("problem", "The recorded input does not establish the stated calculation.");
  }

  private static ObjectNode value() {
    ObjectNode value = N.objectNode().put("callState", "CONFIRMED_DIRECT");
    var operands = value.putObject("expression").put("operator", "OTHER").putArray("operands");
    operands.addObject().put("kind", "LITERAL").put("expression", "1");
    operands.addObject().put("kind", "MEASURE").putObject("ref")
        .put("taskRef", "local:neutral").put("category", "measures").put("path", "/ontology/measures/2");
    return value;
  }

  private static String slot(ObjectNode before, ObjectNode after, ObjectNode current, JsonNode issue) throws Exception {
    var method = OntologyReviewedComposition.class.getDeclaredMethod("nativeUnchangedOperandIssueSlot",
        ObjectNode.class, ObjectNode.class, ObjectNode.class, JsonNode.class);
    method.setAccessible(true);
    try { return (String) method.invoke(null, before, after, current, issue); }
    catch (InvocationTargetException failed) {
      if (failed.getCause() instanceof RuntimeException cause) throw cause;
      throw failed;
    }
  }
}
