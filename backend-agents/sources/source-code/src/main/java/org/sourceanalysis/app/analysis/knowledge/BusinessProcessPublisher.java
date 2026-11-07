package org.sourceanalysis.app.analysis.knowledge;

/** Publishes one closed repository business-process discovery result. */
public interface BusinessProcessPublisher {

  BusinessProcessPublication publish(ProcessDiscoveryResult result);

  /** Typed Step07 ontology seam; legacy process-only implementations remain valid. */
  default OntologyPublication publish(OntologyDiscoveryResult result) {
    throw new UnsupportedOperationException("ontology publication is not implemented by this publisher");
  }
}
