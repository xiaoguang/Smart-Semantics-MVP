# Scoped BUSINESS_BINDING v2 preparation tests — 2026-10-25

Owning plan: [multiple-subject Bv2 preparation brief](../.workspace/ontology-production-remediation-20261025/briefs/multiple-subject-bv2-preparation-tests.md)

Added the bounded test seam:

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedBindingRequestTest.java`
- Narrowly exposed `sourceResponse`, `parseV2`, and `validate` as package-private in `OntologyScopedReferenceValidationTest`; its four existing test bodies were not changed.

The five selectors cover actual Validator-backed R outcomes, two accepted relation bindings, invalid-sibling isolation, explicit zero bindings, missing/mismatched proof rejection, unchanged five-field snapshot serialization, old BUSINESS_BINDING v1 reopen, v2 provider/schema/byte-budget assertions, and unknown scoped protocol rejection. The same neutral P03 manifest is used; B dependencies are taken from its declared LOCAL/R/C closure, with actual C preparations and existing validated L snapshots.

No model, agent, API, source scan, build, or test was run in this assignment. Parent serial verification remains authoritative; no passing result is claimed here.

## Exact-scene correction — 2026-10-25

The test class now selects the first actual BUSINESS_BINDING manifest task for
the real R `referenceTaskRef`, reads that task's own `candidateKey`, and finds
the unique R `fixedComparisons` entry with the same `candidateKey`. Relation
records are filtered by the actual R task ref and the escaped
`/comparisons/<comparisonKey>/bindings/<index>/relation` scene prefix.

The full R response and prerequisite snapshots remain unchanged. The invalid
sibling mutation changes only binding 1 in that exact B scene and asserts
binding 0 survives in the same scene. The zero-binding mutation changes only
that scene's source matches, asserts no valid relations remain in that scene,
and preserves any valid relation records in the other R scenes before the B
empty-catalog assertion.

Exact fixture facts retained from the parent RED: the neutral SOURCE_SELECTION
R fixture has multiple `fixedComparisons` scenes; the previous zero-binding
test changed only the first scene while asserting no relation in all scenes.
The root run compiled all five methods: the old wire control passed, three B
factory failures are genuine unimplemented behavior, and the zero-binding
failure occurred before B factory execution because of this test-scope error.
No test, build, model, agent, API, or runner was invoked for this correction;
no GREEN result is claimed.
