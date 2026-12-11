package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.*;
import java.lang.reflect.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class OntologyPreparationAuditCliTest {
  private static final String RUN = "analysis-run:" + "a".repeat(64);

  @Test void auditSelectionIsCanonicalAndSeparateFromExecutionScope() throws Exception {
    var result = parse("inspect", List.of("--run", RUN, "--format", "json",
        "--preparation-audit", "true", "--audit-task-ref", "task-z", "--audit-task-ref", "task-a"));
    var accessor = result.getClass().getDeclaredMethod("tasks"); accessor.setAccessible(true);
    assertThat(accessor.invoke(result)).isEqualTo(List.of("task-a", "task-z"));
  }

  @Test void auditIntentCannotDispatchOrAcceptDuplicateOrUnknownOptions() throws Exception {
    var base = new ArrayList<>(List.of("--run", RUN, "--format", "json",
        "--preparation-audit", "true", "--audit-task-ref", "task-a"));
    assertThatThrownBy(() -> parse("execute-step", base)).isInstanceOf(IllegalArgumentException.class);
    var duplicate = new ArrayList<>(base); duplicate.addAll(List.of("--audit-task-ref", "task-a"));
    assertThatThrownBy(() -> parse("inspect", duplicate)).isInstanceOf(IllegalArgumentException.class);
    var unknown = new ArrayList<>(base); unknown.addAll(List.of("--source-file", "/private/source"));
    assertThatThrownBy(() -> parse("inspect", unknown)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void savedReceiptQueryAcceptsOnlyAnExactContentAddress() throws Exception {
    var query = new ArrayList<>(List.of("--run", RUN, "--format", "json",
        "--preparation-audit-ref", "ontology-preparation-audit:" + "b".repeat(64)));
    assertThat(parse("inspect", query)).isNotNull();
    query.addAll(List.of("--preparation-audit", "true"));
    assertThatThrownBy(() -> parse("inspect", query)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentReadinessIsExplicitReadOnlyAndCannotReinterpretSavedReceipts() throws Exception {
    var result = parse("inspect", List.of("--run", RUN, "--format", "json",
        "--preparation-audit", "true", "--audit-task-ref", "task-a",
        "--preparation-audit-mode", "current-readiness"));
    var mode = result.getClass().getDeclaredMethod("currentReadiness"); mode.setAccessible(true);
    assertThat(mode.invoke(result)).isEqualTo(true);
    assertThatThrownBy(() -> parse("inspect", List.of("--run", RUN, "--format", "json",
        "--preparation-audit-ref", "ontology-preparation-audit:" + "b".repeat(64),
        "--preparation-audit-mode", "current-readiness"))).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> parse("inspect", List.of("--run", RUN, "--format", "json",
        "--preparation-audit", "true", "--audit-task-ref", "task-a",
        "--preparation-audit-mode", "unknown"))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentReadinessCannotAuthorizeClosingEvenWithCompleteAndMatchingIdentifiers() throws Exception {
    var json = new com.fasterxml.jackson.databind.ObjectMapper();
    var current = json.createObjectNode().put("schemaVersion", "ontology-current-readiness-audit")
        .put("complete", true).put("runId", RUN).put("executionAuthorized", false);
    var guard = OntologyConfiguredRuntime.class.getDeclaredMethod("requireClosurePreparationAudit",
        com.fasterxml.jackson.databind.node.ObjectNode.class); guard.setAccessible(true);
    assertThatThrownBy(() -> guard.invoke(null, current)).isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);
    var strict = json.createObjectNode().put("schemaVersion", "ontology-use-preparation-audit");
    assertThatCode(() -> guard.invoke(null, strict)).doesNotThrowAnyException();
  }

  private static Object parse(String operation, List<String> options) throws Exception {
    try {
      var type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$PreparationAuditArguments");
      var method = type.getDeclaredMethod("parse", String.class, List.class); method.setAccessible(true);
      return method.invoke(null, operation, options);
    } catch (ClassNotFoundException | NoSuchMethodException absent) {
      throw new AssertionError("Read-only preparation CLI is unavailable", absent);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof Exception cause) throw cause;
      throw new AssertionError(e.getCause());
    }
  }
}
