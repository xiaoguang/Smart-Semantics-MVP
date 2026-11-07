package org.sourceanalysis.app.adapter.provider;

import java.util.Objects;
import java.util.function.Consumer;

/** Shared transport seam for a model that accepts canonical structured input and returns JSON. */
public interface StructuredModelProvider {

  StructuredModelResponse generate(StructuredModelRequest request);

  default StructuredModelResponse generate(
      StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
    Objects.requireNonNull(request, "structured model request");
    Objects.requireNonNull(rawObserver, "raw observer").accept(StructuredModelRawCapture.unavailable());
    return generate(request);
  }
}
