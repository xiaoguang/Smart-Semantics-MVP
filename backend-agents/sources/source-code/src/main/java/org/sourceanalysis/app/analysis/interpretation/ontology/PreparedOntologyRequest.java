package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Objects;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Fully measured request material, including its content fingerprint. */
public record PreparedOntologyRequest(
    OntologyReadingPacket packet,
    StructuredModelRequest request,
    String fingerprint,
    long inputUtf8Bytes,
    long schemaUtf8Bytes,
    long instructionsUtf8Bytes,
    long visibleRequestUtf8Bytes,
    long outputReserveBytes) {

  public PreparedOntologyRequest {
    Objects.requireNonNull(packet, "packet");
    Objects.requireNonNull(request, "request");
    if (fingerprint == null || fingerprint.isBlank()) {
      throw new IllegalArgumentException("fingerprint is required");
    }
    if (inputUtf8Bytes < 0
        || schemaUtf8Bytes < 0
        || instructionsUtf8Bytes < 0
        || visibleRequestUtf8Bytes < 0
        || outputReserveBytes < 1) {
      throw new IllegalArgumentException("request byte measurements are invalid");
    }
  }

  /** A newly parsed defensive schema copy, never the request's mutable transport representation. */
  public JsonNode schema() {
    return new CanonicalJsonCodec().parseCanonical(request.outputJsonSchema()).deepCopy();
  }
}
