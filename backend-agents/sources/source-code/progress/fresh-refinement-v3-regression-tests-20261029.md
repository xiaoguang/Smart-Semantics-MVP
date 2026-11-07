# Progress: refinement V3 material regression tests

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add two focused material/schema regression tests for typed action targets and shared-enum fast recipes. No production/resource edits or test/build execution.
- Owning plan: T3 section A in `docs/plans/evidence-ontology-fresh-recognition-thin-remediation-design-20261029.md`, as extended by root review.
- Approved inputs: Existing neutral fixture and current V3 material API; root's two regression findings.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Added an action-target category test using neutral object/action/measure candidate keys and two requested-kind variants.
- Added a V3 fast/shared-enum recipe test using the existing scoped-fast V2 fixture path.
- Documented the exact selectors and coverage boundaries in `.workspace/fresh-recognition-thin-remediation-20261029/reports/material-regression-tests.md`.

## Current state

- Tests are ready for root's serial compile/RED/GREEN checks. No test/build was run here.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterialV2Test.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/material-regression-tests.md`
- `progress/fresh-refinement-v3-regression-tests-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source inspection | Read-only | V3 currently builds on non-fast V2; Overlay target categories are objects/actions. |
| Tests/compile/build | Not run | Root owns serial verification. |

## Decisions

- Preserve existing V1/V2 tests and add only V3 selectors for the confirmed regressions.
- Test the exact serialized V3 request/schema via the shared `assertActualV3RequestCopies` helper.
- Keep response closure/directory/overlay and replay concerns outside this material-only assignment.

## Blockers

- None for the bounded test-author task. Runtime behavior remains unverified until root's serialized checks.

## Exact next action

- Root to run the four focused V3 material selectors after implementation changes.

## Resume checks

- No production, prompt, fixture-resource, or shared model-config edits were made.

## Plan closeout destinations

- Durable decisions: T3 remediation design section A.
- Remaining issues: listed in the report coverage boundary.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/material-regression-tests.md`.
