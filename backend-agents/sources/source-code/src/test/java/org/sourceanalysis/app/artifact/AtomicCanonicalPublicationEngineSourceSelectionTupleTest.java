package org.sourceanalysis.app.artifact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

/** Core accepts the named SOURCE tuple without widening ordinary semantic or v9 publications. */
class AtomicCanonicalPublicationEngineSourceSelectionTupleTest {
  private static final String ADMISSION = OntologyUsePublicationContract
      .semanticSchema("ontology-use-admission-v2");
  private static final String CATALOG = OntologyUsePublicationContract
      .SHARED_MATERIALS_CATALOG_SCHEMA;
  private static final String COVERAGE = OntologyUsePublicationContract
      .SOURCE_SELECTION_COVERAGE_SCHEMA;
  private static final String RESULTS = OntologyUsePublicationContract
      .semanticSchema("ontology-use-round-result-v3");
  private static final String SOURCE_MAP = OntologyUsePublicationContract
      .semanticSchema("ontology-use-source-map-v2");

  @Test
  void sourceSelectionTupleIsAcceptedOnlyWithItsProducerAndExactSiblingSchemas() throws Exception {
    List<ArtifactDescriptor> exact = sourceTuple(ADMISSION, CATALOG, COVERAGE, RESULTS, SOURCE_MAP);
    assertEquals(List.of(
        "ontology-admission.json",
        "ontology-catalog.json",
        "ontology-coverage.json",
        "ontology-pair-results.jsonl",
        "ontology-source-map.jsonl"),
        ontologyCatalogFiles(OntologyUsePublicationContract.PRODUCER, exact));

    assertNull(ontologyCatalogFiles(OntologyUsePublicationContract.PRODUCER,
        replaceSchema(exact, "ontology-catalog.json",
            OntologyUsePublicationContract.semanticSchema("ontology-use-catalog-v2"))));
    assertNull(ontologyCatalogFiles(OntologyUsePublicationContract.PRODUCER,
        replaceSchema(exact, "ontology-pair-results.jsonl",
            OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v2"))));
    assertNull(ontologyCatalogFiles("v9", exact));
  }

  private static List<ArtifactDescriptor> sourceTuple(
      String admission, String catalog, String coverage, String results, String sourceMap) {
    return List.of(
        descriptor("ontology-admission.json", OntologyCatalogPublisher.ADMISSION_TYPE, admission, false),
        descriptor("ontology-catalog.json", OntologyCatalogPublisher.CATALOG_TYPE, catalog, false),
        descriptor("ontology-coverage.json", OntologyCatalogPublisher.COVERAGE_TYPE, coverage, false),
        descriptor("ontology-pair-results.jsonl", OntologyCatalogPublisher.PAIR_RESULTS_TYPE, results, true),
        descriptor("ontology-source-map.jsonl", OntologyCatalogPublisher.SOURCE_MAP_TYPE, sourceMap, true));
  }

  private static ArtifactDescriptor descriptor(String file, String type, String schema, boolean jsonl) {
    return new ArtifactDescriptor(file, type, schema,
        ArtifactId.parse("source-tuple-test:" + "a".repeat(64)),
        jsonl ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON,
        1, Sha256Digest.parse("b".repeat(64)));
  }

  private static List<ArtifactDescriptor> replaceSchema(
      List<ArtifactDescriptor> descriptors, String file, String schema) {
    List<ArtifactDescriptor> result = new ArrayList<>(descriptors);
    for (int i = 0; i < result.size(); i++) {
      ArtifactDescriptor descriptor = result.get(i);
      if (file.equals(descriptor.fileName())) {
        result.set(i, new ArtifactDescriptor(descriptor.fileName(), descriptor.artifactType(), schema,
            descriptor.artifactId(), descriptor.mediaType(), descriptor.sizeBytes(), descriptor.sha256()));
        return List.copyOf(result);
      }
    }
    throw new AssertionError("missing descriptor: " + file);
  }

  @SuppressWarnings("unchecked")
  private static List<String> ontologyCatalogFiles(String producer, List<ArtifactDescriptor> descriptors)
      throws Exception {
    Method method = AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
        "ontologyCatalogFiles", String.class, List.class);
    method.setAccessible(true);
    return (List<String>) method.invoke(null, producer, descriptors);
  }
}
