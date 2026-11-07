package org.sourceanalysis.app.analysis.knowledge;

import java.util.Objects;

/**
 * Deep Step07 seam that discovers, reconstructs, and consolidates repository business processes.
 */
public interface BusinessProcessDiscovery {

  ProcessDiscoveryResult discover(ProcessDiscoveryRequest request);

  /** Typed ontology publication seam; legacy discovery implementations remain source-compatible. */
  default OntologyDiscoveryResult discover(OntologyDiscoveryRequest request) {
    Objects.requireNonNull(request, "ontology discovery request");
    throw new UnsupportedOperationException("ontology pair discovery is not configured");
  }
}
