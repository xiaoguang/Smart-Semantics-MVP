package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.runtime.OntologyRunOutput;

/** Run-bound capability issued only after configured protected-correction authentication. */
public final class ConfiguredByTargetCorrectionVerifier {
  private final Function<ObjectNode, Verified> verifier;
  private final java.util.function.Supplier<VerifiedHistory> historyVerifier;

  ConfiguredByTargetCorrectionVerifier(Function<ObjectNode, Verified> verifier) {
    this(verifier, null);
  }

  ConfiguredByTargetCorrectionVerifier(Function<ObjectNode, Verified> verifier,
      java.util.function.Supplier<VerifiedHistory> historyVerifier) {
    this.verifier = Objects.requireNonNull(verifier);
    this.historyVerifier = historyVerifier;
  }

  public Verified verify(ObjectNode receipt) { return verifier.apply(receipt); }

  public VerifiedHistory verifyHistory() {
    if (historyVerifier == null) throw new IllegalStateException("protected history verifier unavailable");
    return historyVerifier.get();
  }

  public static final class VerifiedHistory {
    private final String stableIdentity, policySha256;
    private final int usedAttempts;
    VerifiedHistory(String stableIdentity, String policySha256, int usedAttempts) {
      this.stableIdentity = Objects.requireNonNull(stableIdentity);
      this.policySha256 = Objects.requireNonNull(policySha256);
      this.usedAttempts = usedAttempts;
    }
    public String stableIdentity() { return stableIdentity; }
    public String policySha256() { return policySha256; }
    public int usedAttempts() { return usedAttempts; }
    public int nextRound() { return usedAttempts + 1; }
  }

  public static final class Verified {
    private final ObjectNode wrapper;
    private final List<ArtifactReference> upstream;
    private final OntologyRunOutput originalOutput;
    Verified(ObjectNode wrapper, List<ArtifactReference> upstream, OntologyRunOutput originalOutput) {
      this.wrapper = Objects.requireNonNull(wrapper).deepCopy();
      this.upstream = List.copyOf(upstream);
      this.originalOutput = Objects.requireNonNull(originalOutput);
    }
    public ObjectNode wrapper() { return wrapper.deepCopy(); }
    public List<ArtifactReference> upstream() { return upstream; }
    public OntologyRunOutput originalOutput() { return originalOutput; }
  }
}
