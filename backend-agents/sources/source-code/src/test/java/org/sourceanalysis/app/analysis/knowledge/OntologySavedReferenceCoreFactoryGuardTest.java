package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OntologySavedReferenceCoreFactoryGuardTest {
  @Test
  void missingFiniteAcceptanceIsRejectedBeforeReadingParentJournalOrSource() {
    assertThatThrownBy(() -> OntologyReviewedComposition.openSavedReferenceCore(
        null, null, null, null, null, null, null, null, null, null, null, null, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SCOPED_ACCEPTANCE_REQUIRED");
  }
}
