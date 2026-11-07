# Progress: ontology refinement finite history production

- Status: IMPLEMENTED; direct verification has one fixture-test assertion discrepancy pending root direction.
- Scope: only `OntologyRefinementHistory` and the two-layer detailed contract. No runtime, storage,
  renderer, test, fixture, source capture, model, or business execution change.

## Implemented

- Added the public static bounded loader
  `OntologyRefinementHistory.load(OntologyRefinementInput, Path, String, VerifiedSourceTextSet)`.
- It hash-checks the manifest and every declared input, binds exact source basis/scope/index
  membership, replays the closed relation/facet operation set with partial-before and absent-before
  checks, and isolates only the stale target.
- It verifies frozen source witnesses against the supplied verified bytes, preserves independent
  siblings, joins relation cards by exact reference, reconstructs source facets through the
  index/canonical/member/payload chain, and keeps optional canonical facets.
- It also supports the root-authorized optional finite ancestry manifest: all declared artifacts
  are byte/hash checked; bindings and indexes are retained in effective metadata; selected raw
  responses are added once as byte-stable Base64 raw-artifact values. No historical output is
  promoted to formal admission and no Provider is called.

## Direct verification

- Command: root serial wrapper with the immutable `t04-t08-current-check/classpath.txt`, compiling
  the new source and running only `OntologyRefinementHistoryTest`.
- Result: main compile passed; test compile passed; 2 of 3 tests passed.
- Remaining assertion: the valid replay test calls recursive Jackson
  `catalog.path("objects").findValuesAsText("name")` and expects only three object names. The
  retained frozen receipt property has its own `name`, so the actual recursive result contains the
  required fourth property name. The same test separately asserts that this property remains under
  the receipt object. Production code deliberately preserves the property rather than dropping or
  renaming it to make the assertion pass.
- Receipt: `.workspace/ontology-two-layer-implementation-20261023/verification/t04-history-production-green/results.json`.

## Next

- Root decision is needed on the conflicting test assertion before calling this direct suite green.
- After that, use the root serial wrapper for the real four-stage frozen manifest probe; do not run
  Maven, broad suites, live source access, or business/model calls.
