package org.sourceanalysis.app.adapter.cli;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Consumer;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Thin admission adapter inside the existing request journal; replay never enters this adapter. */
final class SharedReadingBudgetProvider implements StructuredModelProvider {
  private final PrivateModelJobResultStore store;
  private final ReadingBudgetBinding budget;
  private final String executionIdentity;
  private final StructuredModelProvider delegate;

  SharedReadingBudgetProvider(PrivateModelJobResultStore store, ReadingBudgetBinding budget,
      String executionIdentity, StructuredModelProvider delegate) {
    this.store = Objects.requireNonNull(store);
    this.budget = Objects.requireNonNull(budget);
    this.executionIdentity = Objects.requireNonNull(executionIdentity);
    this.delegate = Objects.requireNonNull(delegate);
  }

  @Override public StructuredModelResponse generate(StructuredModelRequest request) {
    return generate(request, ignored -> {});
  }

  static String logicalKey(StructuredModelRequest request) {
    return RunJournalStructuredProvider.requestKey(request,
        new ModelRuntimeIdentityV1("configured-reading", "request", "bound", "read-only"));
  }

  static String physicalKey(String executionIdentity, StructuredModelRequest request) {
    return SourceAnalysisExecution.sha256(
        (executionIdentity + "\u0000" + logicalKey(request)).getBytes(StandardCharsets.UTF_8));
  }

  @Override public StructuredModelResponse generate(StructuredModelRequest request,
      Consumer<StructuredModelRawCapture> rawObserver) {
    Objects.requireNonNull(rawObserver, "raw observer");
    String logical = logicalKey(request);
    String physical = physicalKey(executionIdentity, request);
    try {
      store.reserveOntologyReadingStart(budget, physical, logical);
    } catch (IllegalStateException rejected) {
      throw new StructuredModelProviderFailure(rejected.getMessage(), false, false,
          rejected.getMessage(), rejected);
    }
    StructuredModelResponse response;
    var captured = new java.util.concurrent.atomic.AtomicReference<StructuredModelRawCapture>();
    Consumer<StructuredModelRawCapture> observe = raw -> {
      captured.set(raw);
      if (raw.status() != StructuredModelRawCapture.Status.NOT_AVAILABLE)
        store.writeOntologyRaw(physical, raw);
      rawObserver.accept(raw);
    };
    try {
      response = delegate.generate(request, observe);
    } catch (StructuredModelProviderFailure failure) {
      if ((captured.get() == null || captured.get().status() == StructuredModelRawCapture.Status.NOT_AVAILABLE)
          && failure.rawResponse().isPresent())
        observe.accept(StructuredModelRawCapture.fromActual(failure.rawResponse().orElseThrow()));
      if (failure.requestStarted()) {
        store.observeOntologyReadingStart(budget, physical);
        if (failure.requestEnded()) store.finishOntologyReadingStart(budget, physical, true);
      } else {
        // The delegate's bounded failure contract proves that no child request started.
        String proof = SourceAnalysisExecution.sha256(
            ("configured-reading-proven-no-start-v1\u0000" + physical + "\u0000" + failure.reasonCode())
                .getBytes(StandardCharsets.UTF_8));
        store.finishProvenOntologyPreDispatchRejection(budget, physical, logical, proof);
      }
      throw failure;
    }
    // An untyped exception or unknown termination retains its reservation and in-flight slot.
    Objects.requireNonNull(response, "configured reading Provider response missing; termination unknown");
    store.observeOntologyReadingStart(budget, physical);
    store.finishOntologyReadingStart(budget, physical, true);
    return response;
  }
}
