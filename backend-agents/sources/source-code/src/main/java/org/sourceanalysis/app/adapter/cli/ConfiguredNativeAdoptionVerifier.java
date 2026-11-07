package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;
import java.util.function.Function;
import java.util.List;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.runtime.OntologyRunOutput;

/** Run-bound verifier issued only by the configured runtime. */
public final class ConfiguredNativeAdoptionVerifier {
  private final Function<ObjectNode, Verified> verifier;

  ConfiguredNativeAdoptionVerifier(Function<ObjectNode, Verified> verifier) {
    this.verifier = Objects.requireNonNull(verifier);
  }

  public Verified verify(ObjectNode adoption) {
    return verifier.apply(adoption);
  }

  /** Values derived together from the reauthenticated checkpoints. */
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
