package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;

/**
 * Immutable, deterministic P10 projection of a use-first candidate catalog and its review overlay.
 *
 * <p>The view is derived data. It never changes a compact P09 catalog, a first-round definition, or
 * an admitted response address. Consumers receive defensive JSON copies so Markdown, HTML, and
 * artifact readers cannot accidentally share mutable state.
 */
public final class OntologyUseCatalogView {
  private final ObjectNode value;

  OntologyUseCatalogView(ObjectNode value) {
    this.value = Objects.requireNonNull(value, "ontology use catalog view").deepCopy();
  }

  /** Returns a detached canonical-view tree for deterministic downstream rendering. */
  public ObjectNode toJson() {
    return value.deepCopy();
  }
}
