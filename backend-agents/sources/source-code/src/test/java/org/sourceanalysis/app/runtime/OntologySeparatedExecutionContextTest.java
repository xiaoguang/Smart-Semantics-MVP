package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Tests callback isolation only; this trusted Java seam is not semantic/source verification. */
class OntologySeparatedExecutionContextTest {
  private static final String CONTEXT_TYPE =
      "org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext";
  private static final AnalysisRunId RUN_ID =
      AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
  private static final ArtifactControls CONTROLS =
      new ArtifactControls(
          Sha256Digest.parse("b".repeat(64)),
          Sha256Digest.parse("c".repeat(64)),
          Sha256Digest.parse("d".repeat(64)),
          null,
          new ArtifactPolicyRegistryReference(
              ArtifactId.parse("artifact-policy-registry:" + "e".repeat(64)),
              Sha256Digest.parse("f".repeat(64))));

  @Test
  void bindsAnEmptySeparatedContextWithoutExecutingWorkOrManufacturingOldInput() throws Exception {
    AtomicInteger calls = new AtomicInteger();

    Object context =
        createContext(
            (runId, controls) -> {
              calls.incrementAndGet();
              throw new AssertionError("factory must bind work without executing it");
            });

    assertThat(calls.get()).isZero();
    assertThat((List<?>) callAccessor(context, "tasks")).isEmpty();
    assertThat(callAccessor(context, "isSeparatedBusinessView")).isEqualTo(Boolean.TRUE);
    assertThatThrownBy(() -> callAccessor(context, "input"))
        .isInstanceOf(IllegalStateException.class);
    assertThat(calls.get()).isZero();
  }

  @Test
  void executesTheBoundWorkOnlyOnDemandOnceAndRejectsNullCallbacksOrArguments() throws Exception {
    AtomicInteger calls = new AtomicInteger();
    AtomicReference<AnalysisRunId> observedRunId = new AtomicReference<>();
    AtomicReference<ArtifactControls> observedControls = new AtomicReference<>();
    IllegalStateException callbackFailure = new IllegalStateException("callback marker");
    BiFunction<AnalysisRunId, ArtifactControls, OntologyRunOutput> work =
        (runId, controls) -> {
          calls.incrementAndGet();
          observedRunId.set(runId);
          observedControls.set(controls);
          throw callbackFailure;
        };
    Object context = createContext(work);
    Method execute =
        context
            .getClass()
            .getDeclaredMethod(
                "executeSeparatedBusinessView", AnalysisRunId.class, ArtifactControls.class);
    execute.setAccessible(true);

    assertThat(calls.get()).isZero();
    assertThatThrownBy(() -> invoke(execute, context, RUN_ID, CONTROLS))
        .isSameAs(callbackFailure);
    assertThat(calls.get()).isEqualTo(1);
    assertThat(observedRunId.get()).isSameAs(RUN_ID);
    assertThat(observedControls.get()).isSameAs(CONTROLS);
    assertThatThrownBy(() -> invoke(execute, context, null, CONTROLS))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> invoke(execute, context, RUN_ID, null))
        .isInstanceOf(NullPointerException.class);
    assertThat(calls.get()).isEqualTo(1);
    assertThatThrownBy(() -> createContext(null)).isInstanceOf(NullPointerException.class);
  }

  private static Object createContext(
      BiFunction<AnalysisRunId, ArtifactControls, OntologyRunOutput> work) throws Exception {
    Class<?> contextType = Class.forName(CONTEXT_TYPE);
    Method factory = contextType.getDeclaredMethod("separatedBusinessView", BiFunction.class);
    factory.setAccessible(true);
    return invoke(factory, null, work);
  }

  private static Object callAccessor(Object target, String name) throws Exception {
    Method method = target.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, target);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }
}
