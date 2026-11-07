# M1 private runtime implementation — 2026-10-26

Scope was limited to `OntologyConfiguredRuntime`, the M1 factual status in the
memory-thin remediation plan, and this progress note.

The recorded root API RED established that the existing private handoff lacked
the required seven-argument overload and the `RefinementScopedBase.input()`
accessor. The implementation adds that overload and appends the input to the
existing private record. With a real `Scope` and `Budget`, the initial strict
reader now constructs the handoff input directly: computation uses
`readScopedCanonical`; reference, business-binding, and null-kind mixed stages
use `readScopedCatalog`, retaining its typed verified prerequisites. The legacy
five-argument source-menu route delegates with both values absent and builds no
synthetic input.

`prepareScopedRefinement` now supplies the plan scope and budget to the private
handoff and consumes its input after a fail-closed null check. It no longer
opens `OntologyArtifactReader.openScopedRefinementBase` for this same
preparation. Public reader behavior and independent executor/publisher checks
were not changed.

No tests, Java, Maven, customer tools, development runner, model, subprocess,
or network operation were run by this assignment. GREEN, actual second-opener
audit, and all performance measurements remain for the parent’s serial
verification. Generative product/evidence/UI/document content: none.
