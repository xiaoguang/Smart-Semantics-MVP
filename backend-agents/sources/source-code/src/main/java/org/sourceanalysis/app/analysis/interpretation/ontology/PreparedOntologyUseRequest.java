package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;

/** Immutable P05 result ready for a later provider dispatch. */
public final class PreparedOntologyUseRequest {
  private final PreparedUse packet;
  private final StructuredModelRequest request;
  private final String fingerprint;
  private final JsonNode schema;
  private final ObjectNode measurements;
  private final ObjectNode executionIdentity;
  private final String validationPolicy;

  PreparedOntologyUseRequest(
      PreparedUse packet,
      StructuredModelRequest request,
      String fingerprint,
      JsonNode schema,
      ObjectNode measurements,
      ObjectNode executionIdentity) {
    this(packet, request, fingerprint, schema, measurements, executionIdentity, null);
  }

  PreparedOntologyUseRequest(
      PreparedUse packet, StructuredModelRequest request, String fingerprint, JsonNode schema,
      ObjectNode measurements, ObjectNode executionIdentity, String validationPolicy) {
    this.packet = Objects.requireNonNull(packet, "packet");
    this.request = Objects.requireNonNull(request, "request");
    if (fingerprint == null || fingerprint.isBlank()) {
      throw new IllegalArgumentException("fingerprint must be nonblank");
    }
    this.fingerprint = fingerprint;
    this.schema = Objects.requireNonNull(schema, "schema").deepCopy();
    this.measurements = Objects.requireNonNull(measurements, "measurements").deepCopy();
    this.executionIdentity =
        Objects.requireNonNull(executionIdentity, "execution identity").deepCopy();
    this.validationPolicy = validationPolicy;
  }

  public PreparedUse packet() {
    return packet;
  }

  public StructuredModelRequest request() {
    return request;
  }

  public String fingerprint() {
    return fingerprint;
  }

  /** Returns a defensive copy of the precise dynamic schema sent with the request. */
  public JsonNode schema() {
    return schema.deepCopy();
  }

  /** Returns real measured request components, not capacity estimates. */
  public ObjectNode measurements() {
    return measurements.deepCopy();
  }

  /** Program-only execution binding used to prove the selected provider before dispatch. */
  public ObjectNode executionIdentity() {
    return executionIdentity.deepCopy();
  }

  String validationPolicy() {
    return validationPolicy;
  }
}
