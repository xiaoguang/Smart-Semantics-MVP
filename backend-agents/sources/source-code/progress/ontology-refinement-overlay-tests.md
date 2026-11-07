# Ontology refinement overlay tests

This T04 test seam defines the smallest behavior contract for the second-layer
overlay. The production seam is expected to expose a package-private
`OntologyRefinementOverlay.applyWire(ObjectNode baseline, ArrayNode decisions)`
for the test adapter; its returned effective catalog is either an
`ObjectNode` or a value with `toJson()` returning one. This wire adapter is a
typed-to-internal-value test seam, not a replacement for the planned formal
`readCanonical(OntologyUseCheckpoint ...)` entry point.

Decisions use `decisionId`, `kind`, `targetKind`, `targetKey`, `before`,
`after`, `leftKey`, `rightKey`, `ownerBefore`, `ownerAfter`, `basisRefs`,
`dependsOn`, and `reasons`. The effective result retains `sourceFacets` and
reports `rejectedDecisions` with a `reasonCode`; explicit isolation reports
quarantined records.

The focused behaviors are:

1. Mismatched typed preimages reject both `PATCH_FIELDS` and `SAME`, keep the
   prior records, and do not quarantine them.
2. An evidenced `SAME` decision combines every source facet, rewrites the
   typed link target, and leaves free-text mentions unchanged.
3. A `DIFFERENT` conflict blocks the corresponding `SAME` merge and preserves
   both objects and their facets.
4. A valid owner move changes the typed owner; an invalid metric operand list
   is rejected while the original ordered operands remain unchanged.
5. Explicit isolation removes the selected property and the real typed link
   dependent on it, while ignoring an incorrect model-supplied `dependsOn`
   entry and retaining an unrelated correct sibling.
6. Equal display names without an explicit decision do not merge distinct
   objects.
7. A decision with an unknown `basisRef` is rejected and leaves the addressed
   record unchanged.
8. A SAME chain `A=B`, `B=C` cannot override an explicit `A DIFFERENT C`
   constraint; all three object records and their source facets remain.

Every ordinary decision fixture now uses a basis already registered by the
target record's `sourceFacets` (`evidence:alpha-1`, `evidence:beta-1`,
`evidence:gamma-1`, `evidence:prop-total`, `evidence:prop-good`,
`evidence:prop-bad`, or `evidence:metric-net`). The unknown-basis case is
intentional and verifies the evidence gate; production must not weaken that
gate to accommodate a test-only basis.

`overlay-baseline.json` is a synthetic typed-projection fixture. It mirrors
the field shapes needed by these behaviors and deliberately does not claim to
be a complete formal checkpoint or an imported customer report. Its IDs are
test-local synthetic IDs; the object `sourceFacets` retain definitions, facts,
conditions, and basis references so the tests can detect accidental loss of
source evidence.

No test, build, model, or analysis command was run while authoring this seam.
