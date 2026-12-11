package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class OntologySavedReferenceCoreConsumerBoundaryTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;

  @Test
  void wholeRecordProjectionRejectsPartialCoreInsteadOfReturningLegacySupplierOrCardinality() {
    ObjectNode partial = N.objectNode().put("schemaVersion", "ontology-saved-reference-core-view");
    partial.putArray("acceptedReferenceCores").addObject().put("targetRecordRef", "record:target");
    partial.putArray("candidateSourceIndex").addObject()
        .put("targetRecordRef", "record:target")
        .putObject("cardinalityCandidate").put("state", "KNOWN").put("value", 1);

    ObjectNode staleSupplier = N.objectNode().put("id", "record:target").put("kind", "relations")
        .put("fromRef", "object:receipt").put("toRef", "object:supplier")
        .put("supplierField", "supplier_id");
    staleSupplier.putObject("cardinality").put("state", "KNOWN").put("value", 1);
    partial.putArray("recordPool").addObject()
        .put("recordRef", "record:target")
        .put("revisionSha256", "a".repeat(64))
        .set("value", staleSupplier);
    partial.putArray("effectiveMembership").addObject()
        .put("recordRef", "record:target")
        .put("revisionSha256", "a".repeat(64));
    partial.putArray("candidateMembership");
    partial.putObject("scopePlan").putArray("scopes");

    for (boolean candidates : new boolean[] {false, true}) {
      assertThatThrownBy(() -> OntologyReviewedComposition.issueGuidedViewForMembership(partial, candidates))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("PARTIAL_VALUE_NOT_SUPPORTED");
    }
  }
}
