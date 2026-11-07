# Ontology refinement history fixture

This is a small synthetic/clipped replay fixture. It is not a copy of the private
run-4 outputs and it is not an official business catalog or semantic proof.

The input index keeps only the actual root shape (`definitions`, `uses`, and
`taskIndex`). Its three LOCAL task entries and pipe-address record IDs are
synthetic fixture identities. The canonical definition excerpt follows the
actual cross-group shape: string definitions, object facts, string members, and
object `memberRefs`; it deliberately has no `facets` or `sourceFacets`.

The relation baseline and result carry the same complete three-object business
arrays and the relation result is the exact business-array input to the Facet
baseline. The relation operation changes only declared link fields. The Facet
operation then patches one declared receipt property and leaves all links and
other objects unchanged. The final catalog carries the Facet-result business
arrays; it deliberately omits node `sourceFacets` and any `relations` root. The
history loader must derive source facets from `index -> canonical definition ->
memberRefs -> input payload`, preserving the full raw entity definition, fact
objects, and conditions. The labels in `history-local-entity.json` are
synthetic test labels, not source evidence.

The relation and facet audit shapes are bounded excerpts of the actual private
run-4 producer fields: `SET_FIELDS`, `SET_PROPERTY_FIELDS`, partial
`before`/`after`/`absentBefore`, `businessProviderCalls`, and
`FROZEN_SOURCE_RANGE` witnesses. The run-4 files were inspected read-only; no
large run-4 file is copied into this fixture. `absentBefore` lists only fields
actually absent from its `before` image.

`history-source.java` is a known literal test document. Its SHA-256 is recorded
in both audit witness records. The witness quote and line range are provenance
for this literal fixture only, not a claim about the private source capture.
The manifest copies the canonical-base prepared `sourceBasis` exactly; it does
not invent a full-input hash, legacy-LF hash, or raw line-ending policy.
