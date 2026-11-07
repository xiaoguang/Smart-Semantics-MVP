# Progress: R-v3 reference contract tests

- Status: COMPLETE (tests authored; root-owned serialized compile/RED/GREEN pending)
- Agent role: Test author
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add at most three narrow R-v3 request/resolver/validator/B-precondition tests from existing neutral scoped fixtures. No production changes or test/build execution.
- Owning design: `.workspace/fresh-recognition-thin-remediation-20261029/reports/reference-v3-minimal-seams.md`.
- Parent-confirmed seams: Reuse `OntologyRequestFactory.prepareScopedRelationUse(...)` with the exact R-v3 protocol; add `OntologyUseResponse.resolveReferenceV3(raw, verifiedSourceMap)` returning a nested immutable `ReferenceResolution` with `toJson`, `fromEntityRef(relationPath)`, and `toEntityRef(relationPath)`; keep `withReferenceEndpointProofs` as the B prerequisite entry with explicit v3 dispatch.
- Test source: `OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase()` and existing `OntologyScopedReferenceValidationTest` / `OntologyScopedBindingRequestTest` helpers.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Reviewed the R-v3 seam report and the existing neutral scoped R/B fixture helpers.
- Sent the root a minimal API and coverage proposal; received confirmation of the resolver/prerequisite method boundaries above.
- Corrected the preceding V3 overlay test to assert metadata-only source-unit locations, require exactly one retained candidate relation before indexing, and use the schema API's `List<?>` error result. Root's focused run reached behavior RED, not compilation failure.
- Corrected the T2C scripted fixture to compare the complete source-map payload from its independent publication row and verify the pair-result digest without demanding duplicate inline map JSON.
- Added a focused R-v3 request/resolution counterexample and a B prerequisite consumer counterexample from the existing neutral scoped reference fixture.
- Kept both V2 controls unchanged. The R-v3 fixture uses alias keys, relation direction, and issued unit keys while preserving the exact parsed/reopened V3 response.
- Corrected the invalid-prior case to set the second binding's source match to `NO`, contradicting its declared candidate binding under the existing validator rule. Both legal direction values remain allowed in the positive test.
- Wrote the v16 LOCAL single-task execution/reopen and empty-B Provider-zero test proposal at `.workspace/fresh-recognition-thin-remediation-20261029/reports/local-v16-empty-b-execution-proposal.md`, identifying the existing runtime helper seams and the current v16 preflight gap.

## Current state

- Exact selectors and the provisional `referenceEvidenceUnits` input contract are recorded in `.workspace/fresh-recognition-thin-remediation-20261029/reports/r-v3-contract-tests.md`.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Focused source/report reads | Read-only | Confirmed the exact existing helper seams and root-confirmed API proposal. |
| Test/build execution | Not run by assignment | Root serializes compilation and RED/GREEN runs. |

## Decisions

- The R-v3 positive case must retain the raw response byte/canonical payload; endpoint resolution remains a separate program value keyed by stable relation JSON pointer.
- V2 preparation/validation tests remain untouched as historical positive controls.
- The test-only proposed request unit table is `referenceEvidenceUnits`, with each row containing an issued `unitKey` plus the existing source/body references, role membership, and one continuous path/SHA/UTF-16 physical range. Tests will not include method text in the table or raw V3 evidence.
- A source alias or issued unit is not enough to pass when an endpoint is absent from valid prerequisites; the B binding gate must only receive validated resolver-derived endpoints.

## Blockers

- None for test authoring. Publisher and fresh-reader independent frozen-source verification remain separate root-owned work.

## Exact next action

- Root to compile and observe the new selectors serially; test author did not run build/test commands.

## Closeout

- Report destination: `.workspace/fresh-recognition-thin-remediation-20261029/reports/r-v3-contract-tests.md`.
