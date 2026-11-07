# Progress: V3 local-target policy correction

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Correct V3 local-target expectations and add a no-objects/no-actions lexical rejection case. Test/report only; no test/build execution.
- Owning plan: T3 section A, root's frozen V3 local-target policy clarification.
- Approved inputs: Existing neutral material fixture and root's review of the V3 action-target RED.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Changed the action-only target schema assertion to accept `local:` syntax because `actions` is requested, even though `objects` is absent.
- Added a measures-only slot where neither `objects` nor `actions` is requested and its owner reference rejects local syntax.
- Kept object/action candidate acceptance, measure/unknown/name rejection, and object-only `from`/`to` checks intact.
- Corrected `reports/material-regression-tests.md` with a clear policy correction and consumer-closure boundary.

## Current state

- Ready for root's serial verification. No tests/builds were run here.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterialV2Test.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/material-regression-tests.md`
- `progress/fresh-v3-local-target-policy-correction-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Test/report inspection | Read-only | `local:` syntax now follows objects OR actions request policy. |
| Tests/build | Not run | Root owns serial verification. |

## Decisions

- `local:` lexical allowance is keyed to whether objects or actions are requested; target existence/category is consumer closure.
- Measures-only is the minimal no-objects/no-actions counterexample through an existing object-reference field.

## Blockers

- None for this correction.

## Exact next action

- Root to rerun the focused V3 action-target selector.

## Resume checks

- No production edits or commands that run tests/builds.

## Plan closeout destinations

- Durable decisions: T3 design and root's clarification.
- Remaining issues: consumer declaration-use/category closure.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/material-regression-tests.md`.
