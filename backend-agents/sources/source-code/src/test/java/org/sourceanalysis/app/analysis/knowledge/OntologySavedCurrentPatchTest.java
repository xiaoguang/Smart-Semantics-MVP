package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Authenticates actual isolated Provider captures, without replaying a hand-authored outcome. */
class OntologySavedCurrentPatchTest {
  @TempDir Path directory;

  @Test
  void authenticatesSavedThirdRoundWithoutPreparingOrReservingAFourthStart() throws Exception {
    var f = OntologyBoundedCurrentRefinerTest.fixture(directory, "saved-third", 2);
    OntologyBoundedCurrentRefinerTest.execute(f, f.read());
    ObjectNode ledger = f.store().ontologyReadingBudget(f.readingBudget());
    Object result = reopen(f.policy(), f.sources(), f.runId(), f.store());
    ObjectNode after = (ObjectNode) call(result, "after");
    assertThat(after).isEqualTo(OntologyCurrentRecordPatch.project(f.policy(), f.response(), f.sources()).after());
    assertThat(call(result, "taskKey")).isEqualTo(f.read().request().taskId());
    assertThat(call(result, "runId")).isEqualTo(f.runId());
    assertThat(call(result, "rawSha256")).isEqualTo(call(reopen(f.policy(), f.sources(), f.runId(), f.store()), "rawSha256"));
    after.removeAll();
    assertThat(((ObjectNode) call(result, "after")).isEmpty()).isFalse();
    assertThat(f.providerCalls()).isEqualTo(1);
    assertThat(f.store().ontologyReadingBudget(f.readingBudget())).isEqualTo(ledger);
  }

  @Test
  void rejectsMissingCaptureWithoutCreatingAStartOrOutcome() throws Exception {
    var f = OntologyBoundedCurrentRefinerTest.fixture(directory, "missing", 2);
    assertThatThrownBy(() -> reopen(f.policy(), f.sources(), f.runId(), f.store()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("CURRENT_PATCH");
    assertThat(f.store().readOntologyOutcome(f.read().request().taskId())).isEmpty();
    assertThat(f.store().readOntologyStarted(f.read().request().taskId())).isEmpty();
    assertThat(f.providerCalls()).isZero();
  }

  @Test
  void rejectsAnotherRunEvenWhenItsTaskNameAndAnswerAreKnown() throws Exception {
    var f = OntologyBoundedCurrentRefinerTest.fixture(directory, "wrong-run", 2);
    OntologyBoundedCurrentRefinerTest.execute(f, f.read());
    assertThatThrownBy(() -> reopen(f.policy(), f.sources(), AnalysisRunId.parse("analysis-run:" + "f".repeat(64)), f.store()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("CURRENT_PATCH");
    assertThat(f.providerCalls()).isEqualTo(1);
  }

  @Test
  void rejectsAReconstructedRequestWithDifferentNamedErrors() throws Exception {
    var f = OntologyBoundedCurrentRefinerTest.fixture(directory, "request-drift", 2);
    OntologyBoundedCurrentRefinerTest.execute(f, f.read());
    ObjectNode wire = f.policy().toJson();
    for (String pointer : new String[] {"/permissions", "/nextRecipe", "/nextRecipe/taskTemplate"})
      ((ObjectNode) wire.at(pointer)).withArray("namedErrors").add("different_registered_issue");
    var drift = OntologyRecordCorrectionPolicy.reopenCurrent(wire);
    assertThatThrownBy(() -> reopen(drift, f.sources(), f.runId(), f.store()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("CURRENT_PATCH");
    assertThat(f.providerCalls()).isEqualTo(1);
  }

  private static Object reopen(OntologyRecordCorrectionPolicy.CurrentPolicy policy,
      VerifiedSourceTextSet sources, AnalysisRunId run, PrivateModelJobResultStore store) throws Exception {
    try {
      Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologySavedCurrentPatch");
      Method method = type.getDeclaredMethod("reopen", OntologyRecordCorrectionPolicy.CurrentPolicy.class,
          VerifiedSourceTextSet.class, AnalysisRunId.class, PrivateModelJobResultStore.class);
      method.setAccessible(true);
      return method.invoke(null, policy, sources, run, store);
    } catch (ClassNotFoundException | NoSuchMethodException missing) {
      throw new AssertionError("RED: saved current PATCH authentication is missing", missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    }
  }

  private static Object call(Object value, String name) throws Exception {
    Method method = value.getClass().getDeclaredMethod(name); method.setAccessible(true);
    return method.invoke(value);
  }
}
