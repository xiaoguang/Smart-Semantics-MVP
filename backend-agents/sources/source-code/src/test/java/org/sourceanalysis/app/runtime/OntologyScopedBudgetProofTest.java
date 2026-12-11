package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.*;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OntologyScopedBudgetProofTest {
  @TempDir Path root;
  @Test void representsAnActuallyAuthorizedLowerConcurrencyWithoutDemandingEight() {
    var proof=new OntologyUseExecutionContext.ScopedReadingBudgetProof(root,"a".repeat(64),"b".repeat(64),
      List.of("entry:one"),407,6,6,"same-account");
    assertThat(proof.cohortMaxConcurrency()).isEqualTo(6);
    assertThat(proof.maxStarts()).isEqualTo(407);
    assertThatThrownBy(()->new OntologyUseExecutionContext.ScopedReadingBudgetProof(root,"a".repeat(64),"b".repeat(64),
      List.of("entry:one"),407,7,6,"same-account")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->new OntologyUseExecutionContext.ScopedReadingBudgetProof(root,"a".repeat(64),"b".repeat(64),
      List.of("entry:one"),407,6,9,"same-account")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->new OntologyUseExecutionContext.ScopedReadingBudgetProof(root,"a".repeat(64),"b".repeat(64),
      List.of("entry:one"),2,1,6,"same-account")).isInstanceOf(IllegalArgumentException.class);
    assertThat(new OntologyUseExecutionContext.ScopedReadingBudgetProof(root,"a".repeat(64),"b".repeat(64),
      List.of("entry:one"),495,6,8,"same-account").cohortMaxConcurrency()).isEqualTo(8);
  }
}
