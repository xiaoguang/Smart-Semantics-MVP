# Progress: ontology refinement history tests

- Status: FOURTH RAW-BYTE TEST ADDED; implementation remains root/Terra-owned and verification pending.
- Agent role: Luna/xhigh testauthor for T04.
- Scope: finite history replay only. No production code, build, JUnit run,
  business execution, model call, source scan, or external call was performed.

## Contract under test

`OntologyRefinementHistory.load(OntologyRefinementInput, Path manifest,
String expectedSha256, VerifiedSourceTextSet)` must be a public API returning
`OntologyRefinementInput.EffectiveCatalog`. The test discovers the type and
method reflectively so the absent seam is an assertion RED rather than a test
compile failure.

The manifest is `ontology-refinement-history-v1` and binds the exact prepared
`sourceBasis` copied from `canonical-base.json`, the finite scope, input index,
definition catalog, two lineage stages, final catalog, and an empty
layout-decision list. Every referenced file has a relative path and exact
SHA-256; the test does not provide a trust flag or arbitrary directory scan.
No invented full-input hash, legacy-LF hash, or raw line-ending policy is part
of the source basis or audit/index wire.

## Four behavior tests

1. A valid relation-then-Facet replay preserves two distinct objects with the
   same display name, their identity/conditions, full raw-source facet
   ancestry resolved through `memberRefs` into the finite input payload, the
   Facet property update, and one explicit typed relation. The inherited
   relation `relation-inherited-136` remains exactly once. The relation card
   is joined by exact key and its `connections`, `constraints`, `actions`, and
   `outcomes` are asserted. Provider calls remain zero.
2. A stale partial `before` isolates only `relation-stock-line`, emits
   `HISTORY_STALE_PARTIAL_BEFORE`, and retains the independent inherited
   relation and receipt object/facet.
3. Removing the relation and Facet witnesses prevents
   `relation-stock-line` from being marked `SOURCE_REVIEWED`, prevents the
   affected property from being upgraded to `AUDITED_BOUNDED_CLAIM`, emits
   `SOURCE_WITNESS_UNVERIFIED`, preserves the correct sibling facets, and does
   not fabricate a relation.
4. A valid history fixture binds one synthetic `RAW_RESPONSE` ancestry artifact
   whose file is written as exact UTF-8 bytes containing Unicode and CRLF line
   endings. The loader must retain the original raw string, emit
   `HISTORY_RAW_ARTIFACT:<sha256>`, and retain the ancestry file hash under
   `metadata.historyAncestry`. This test makes no business-fact assertions and
   does not fabricate source evidence.

## Fixture provenance

`src/test/resources/refinement-v1/history-*` contains a small synthetic/clipped
fixture. The input index uses the actual root shape (`definitions`, `uses`,
`taskIndex`) and three synthetic LOCAL tasks with exact old-style pipe record
addresses. The canonical excerpt uses actual definition/fact/member/memberRef
types and has no prebuilt facets. Relation baseline/result carry the same
complete three-object business arrays and the receipt property exactly matches
the Facet audit `before`; the relation result's business arrays feed the Facet
baseline. The Facet operation changes only its declared receipt property and
keeps all links unchanged. Final nodes also have no prebuilt `sourceFacets` or
`relations` root; the loader must construct source facets from the index,
canonical ID, memberRefs, and actual input payload pointer. Synthetic labels and
empty evidence arrays are fixture data, not semantic proof.

The audit schema and field names were checked against the actual private run-4
relation-explanation and Facet-audit producers, including `SET_FIELDS`,
`SET_PROPERTY_FIELDS`, partial `before`/`after`/`absentBefore`,
`FROZEN_SOURCE_RANGE`, `sourceRelativePath`, `fileSHA`, line range, quote,
`manifestBlobRef`, and zero provider-call metadata. The large run-4 files were
not copied. `history-fixture-README.md` states that the literal Java source and
witness quote are fixture provenance, not official source evidence.

The current source fixture is a known literal UTF-8 document reopened as a
typed `VerifiedSourceTextSet` with the input snapshot and prepared policy
controls; no scanner is used. The canonical input is rebuilt from the existing
`canonical-base.json` through the existing typed wire reader and finite
scope/budget constructors.

## Verification handoff

The resource SHA closure was recomputed read-only after the fixture correction.
Manifest lineage hashes and stage baseline hashes now point to the current
bytes: relation baseline/result and Facet baseline/result are chained without a
hidden semantic jump, while final business arrays are copied from Facet result.
`OntologyRefinementHistoryTest` assertions remain unchanged because they
already assert loader-constructed facets and the actual pipe-address source
refs.

Maven, JUnit, production compilation, and model/business calls are intentionally
left to the root-owned serial verification lease. Root should run the four tests
after Terra implements the reflective API; the current expected RED is the
missing `OntologyRefinementHistory` seam.

## Raw-byte follow-up handoff

- `OntologyRefinementHistoryTest.java` now contains four tests; the existing
  three tests and their direct object-name assertions were retained unchanged.
- No Maven, JUnit, production compilation, model/business call, source scan, or
  external call was performed for this follow-up. Root should run the four tests
  against the current production implementation under the existing serial
  verification lease.
