package org.sourceanalysis.app.analysis.interpretation.ontology;

/** Selects the reference-reading behavior while preserving the persisted protocol identities. */
public enum ReferenceReadingCapability {
  READING_DRIVEN_RECORDS("urn:sourceanalysis:ontology-reference-reading-driven-response", "ontology-reading-driven-catalog", null),
  SCOPED_ENDPOINTS("urn:sourceanalysis:ontology-reference-response-v2", null, null),
  SELECTED_ENDPOINTS_WITH_QUOTES(
      "urn:sourceanalysis:ontology-reference-selected-endpoints-with-quotes",
      "ontology-scoped-catalog-selected-endpoints-with-quotes", null),
  SOURCE_UNITS("urn:sourceanalysis:ontology-reference-response-v3", null, null),
  PRIOR_CORROBORATION(
      "ontology-use-reference-v3-corroboration-v1",
      "ontology-use-scoped-catalog-v3-corroboration-v1",
      "use-first-v3/reference-corroboration.zh.txt"),
  GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION(
      "ontology-use-reference-v3-corroboration-v2",
      "ontology-use-scoped-catalog-v3-corroboration-v2",
      "use-first-v3/reference-corroboration-v2.zh.txt"),
  SOURCE_SELECTION_READING(
      "ontology-use-reference-source-selection-reading-v1",
      "ontology-use-scoped-catalog-source-selection-reading-v1",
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

  /** Whether this protocol groups issued source units and corroborates prior records. */
  public boolean groupedSourceUnitsAndPriorCorroboration() {
    return this == GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION
        || this == SOURCE_SELECTION_READING;
  }

  public String corroborationPrompt() {
    return corroborationPrompt;
  }

  /** New ordinary preparations select once; frozen old validation rules retain their old wire. */
  public static ReferenceReadingCapability forOrdinaryReading(String validationPolicy) {
    if (OntologyRequestFactory.isReadingDrivenValidationPolicy(validationPolicy))
      return READING_DRIVEN_RECORDS;
    if (OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION.equals(validationPolicy))
      return SELECTED_ENDPOINTS_WITH_QUOTES;
    if (validationPolicy == null || OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2.equals(validationPolicy))
      return SCOPED_ENDPOINTS;
    throw new IllegalArgumentException("unknown first-layer validation policy");
  }

  public static ReferenceReadingCapability forReferenceProtocol(String protocol) {
    for (var capability : values()) {
      if (capability.referenceProtocol.equals(protocol)) return capability;
    }
    return null;
  }

  public static ReferenceReadingCapability forScopedOrchestration(String protocol) {
    if (OntologyUseWireContract.isReadingDrivenSchema(protocol)) return READING_DRIVEN_RECORDS;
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
