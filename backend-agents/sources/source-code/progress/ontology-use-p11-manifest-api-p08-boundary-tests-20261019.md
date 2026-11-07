# P11 manifest API and P08 finite-boundary test handoff — 2026-10-19

Status: TESTS_AUTHORED_HANDOFF; no GREEN claim.

## Scope

This handoff covers the assigned Luna/xhigh fast test-only continuation. The
change does not add production code, schemas, prompts, fixtures outside the
assigned test seams, model calls, network access, customer execution, JDT,
builds, or test execution. Generative model use: none.

The coordination inbox was read before each edit and last reported `No updates
yet`.

## P11 correction

`OntologyConfiguredEntryTest.ConfigFixture.create` now keeps the old technical
`OntologyTaskManifest` separate for its historical singleton/pair selection and
technical manifest fingerprint. It prepares `OntologyUseMaterials` once and
derives both `preparationState` and the dynamic planned task-kind set from the
actual `UseTaskManifest` returned by
`OntologyTaskPlanner.planUses(corpus, preparedMaterials, PROFILE)`. The old
technical manifest is not treated as the use manifest and no new API was
invented.

## P08 direct test additions

`OntologyUseExecutionP08Test` now contains three direct boundary cases using
the existing material/projector, actual manifest, request factory,
prerequisite snapshot, execution, and scripted-provider seams:

1. An actual prepared-source dependency marked `MISSING_REQUIRED_SOURCE`
   reaches an affected R/B request and fails at request preparation, while an
   independent gap-free computation remains preparable.
2. A dynamically measured visible-input limit is placed above an independent
   actual computation and below a larger actual reference request. The
   selected closure asserts denominator-preserving block behavior, the finite
   `ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED` diagnostic, zero provider calls for
   the blocked reference, and continued independent computation dispatch.
3. An actual three-entry projection fixture creates an earlier unresolved R,
   a later valid R, and a computation before both. Two distinct provider
   bindings verify that the later valid request must retain its frozen
   preparation ordinal and provider identity after the earlier R is blocked.
   The test is intentionally a regression contract for the current compacted
   prepared-list routing risk; the current implementation has not been
   changed.

## Verification and next owner

No build, test, compilation, browser run, network, or live/model verification
was run in this handoff, by assignment. Root owns the heavy verification and
should run the focused P11 actual five-kind CLI/configured-runtime selectors
and the P08 direct selectors from this exact source state. Preserve any
resulting RED receipts; this document records authored tests only and does not
claim that the route countercase or any new test is GREEN.

Changed test files:

- `src/test/java/org/sourceanalysis/app/artifact/OntologyConfiguredEntryTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseExecutionP08Test.java`

