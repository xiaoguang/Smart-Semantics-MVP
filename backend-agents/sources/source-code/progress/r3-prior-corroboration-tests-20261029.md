# Progress: R-v3 prior corroboration tests

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add bounded neutral tests for the explicit R-v3 corroboration protocol, exact binding-local prior authority, and validation of an actual B-v2 record under a corroborated owner.
- Owning plan: `docs/modules/evidence-ontology/reference-prior-corroboration.md`
- Review boundary: `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-prior-corroboration-feasibility.md`
- Approved inputs: Parent task and existing neutral `OntologyScopedReferenceValidationTest` / `OntologyScopedBindingRequestTest` fixtures.
- Constraints: Tests/docs only; no build/test execution, production edits, live model calls, business raw reads, commits, or subagents. Preserve unrelated changes in the shared checkout.

## Completed

- Added three direct tests to `OntologyScopedBindingRequestTest` for a versioned R-v3 corroboration protocol, binding-local B availability, rejection of a missing selected-entity confirmation while preserving a valid sibling, and unchanged strict R2/bare-R3 controls.
- The LOCAL failure fixture modifies the actual neutral LOCAL response quote and revalidates it with the real `OntologyResultValidator`. It checks exact quote-mismatch issue paths and obtains the invalid references from the resulting report snapshot; no valid-reference list is edited by hand.
- Corroboration evidence is attached only to the selected R binding's aliases and selected-source match, using a unit registered for the exact selection. The positive assertions check B availability and verify the invalid LOCAL references remain absent from the global validity catalog.
- Corrected Jackson iterator usage from the parent's compiler feedback: `ObjectNode.values()` is consumed as an iterator via a local list helper, and the prior prerequisite wire is typed as `JsonNode` because `toJson()` returns an array node.
- Corrected scene selection after the parent run showed the same frozen current-side record is issued in two comparisons. The target is now the first matching fixed-comparison key in sorted order; legacy controls check every matching comparison, and only the target scene receives positive source-match evidence.
- Added `OntologyScopedBindingRequestTest#corroboratedCurrentOwnerSupportsAnActualValidatedBindingMeasure`. It builds the real B-v2 response for the corroborated relation, parses it against the B schema, and validates an actual non-empty `CURRENT`-owned measure while checking the invalid LOCAL entity and selection remain outside the unchanged global valid-reference catalog.
- Added `r3-prior-corroboration-tests.md` with the exact selectors and verification boundary.

## Current state

- The direct B-v2 record case is ready for parent compile/behavior verification.
- The existing quote mismatch fixture has only the entity and selected source-observation as invalid LOCAL records; B-v2 has no direct property/identity reference field. The test preserves this contract boundary rather than expanding the schema or inventing a field.
- No build or tests are run by this agent; parent owns serialized compile/RED observation.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedBindingRequestTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-prior-corroboration-tests.md`
- `progress/r3-prior-corroboration-tests-20261029.md`

## Verification

No compile or tests were run by this agent. Parent owns serialized compilation and behavior verification for the listed selectors.

## Decisions and boundaries

- Keep the existing R-v2 and bare R-v3 preparation helpers and their expectations unchanged.
- Do not introduce model-supplied privilege fields or promote old invalid records into the global validity set.
- These tests cover direct preparation/validation/B request behavior only. Publisher/fresh Reader recomputation and physical-source re-verification remain outside this bounded unit and require separate coverage.

## Parent next action

Compile and run only:

- `OntologyScopedBindingRequestTest#corroboratingReferenceV3ConfirmsExactQuoteMismatchAndOpensItsBindingOnly`
- `OntologyScopedBindingRequestTest#corroborationRequiresBothSelectedEntityChecksAndKeepsTheValidSibling`
- `OntologyScopedBindingRequestTest#oldReferenceV2AndBareV3CannotUpgradeAQuoteMismatchPrior`

Also compile/run only `OntologyScopedBindingRequestTest#corroboratedCurrentOwnerSupportsAnActualValidatedBindingMeasure`.

Reject setup or compilation failures as non-behavior RED; verify the unsupported explicit protocol behavior separately from the new B-v2 validator case.
