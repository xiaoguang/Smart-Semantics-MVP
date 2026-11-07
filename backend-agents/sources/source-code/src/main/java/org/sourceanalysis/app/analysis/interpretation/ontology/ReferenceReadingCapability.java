package org.sourceanalysis.app.analysis.interpretation.ontology;

/** Selects the reference-reading behavior while preserving the persisted protocol identities. */
public enum ReferenceReadingCapability {
  SCOPED_ENDPOINTS("urn:sourceanalysis:ontology-reference-response-v2", null, null),
  SOURCE_UNITS("urn:sourceanalysis:ontology-reference-response-v3", null, null),
  PRIOR_CORROBORATION(
      "ontology-use-reference-v3-corroboration-v1",
      "ontology-use-scoped-catalog-v3-corroboration-v1",
      "use-first-v3/reference-corroboration.zh.txt"),
  GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION(
      "ontology-use-reference-v3-corroboration-v2",
      "ontology-use-scoped-catalog-v3-corroboration-v2",
      "use-first-v3/reference-corroboration-v2.zh.txt");

  private final String referenceProtocol;
  private final String catalogProtocol;
  private final String corroborationPrompt;

  ReferenceReadingCapability(String referenceProtocol, String catalogProtocol,
      String corroborationPrompt) {
    this.referenceProtocol = referenceProtocol;
    this.catalogProtocol = catalogProtocol;
    this.corroborationPrompt = corroborationPrompt;
  }

  public String referenceProtocol() {
    return referenceProtocol;
  }

  public String catalogProtocol() {
    return catalogProtocol;
  }

  public String corroborationPrompt() {
    return corroborationPrompt;
  }

  public static ReferenceReadingCapability forReferenceProtocol(String protocol) {
    for (var capability : values()) {
      if (capability.referenceProtocol.equals(protocol)) return capability;
    }
    return null;
  }

  public static ReferenceReadingCapability forScopedOrchestration(String protocol) {
    for (var capability : values()) {
      if (capability.referenceProtocol.equals(protocol)
          || (capability.catalogProtocol != null && capability.catalogProtocol.equals(protocol))) {
        return capability;
      }
    }
    return SCOPED_ENDPOINTS;
  }

  public static String previouslyFrozenCorroborationProtocol(String protocol) {
    var grouped = GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION;
    if (grouped.referenceProtocol.equals(protocol)) return PRIOR_CORROBORATION.referenceProtocol;
    if (grouped.catalogProtocol.equals(protocol)) return PRIOR_CORROBORATION.catalogProtocol;
    return protocol;
  }
}
