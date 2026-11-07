# Progress: V3 code-unit evidence tests

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Correct the actual-schema assertion for V3 local references, then add two or three focused V3 registered source-unit evidence tests. Tests only; no production edits or test/build execution.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md` T3 and remediation-design section A.
- Approved inputs: Existing neutral `OntologyRefinementMaterialV2Test` fixtures, current JSON Schemas and the exact V3 code-unit evidence contract from root.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Read repository instructions, the progress template, existing V3 material-test report, and prior refinement V3 progress.
- Replaced the V3 action-target schema-tree assertion with a union/`$ref`-aware issued-enum lookup and validation of schema fragments against the actual root schema and `$defs`.
- Updated only the V3 positive response example to use key-only support entries; V2 quote fixtures remain untouched.
- Added three focused V3 evidence tests for exact registered-unit resolution with CRLF/non-BMP UTF-16 coordinates, rejection of unknown/duplicate/discontinuous units, and slot-specific support-key schema enforcement without quote fields.
- Wrote `.workspace/fresh-recognition-thin-remediation-20261029/reports/v3-unit-evidence-tests.md` with selectors, contract, limits, and outstanding consumer gap.

## Current state

- Test source and report are ready for root's serial compile/RED check. The proposed `resolveIssuedUnit` seam is invoked reflectively so its absence remains a focused behavior failure.

## Changed files

- This progress record.
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterialV2Test.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/v3-unit-evidence-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Read-only | Shared checkout has extensive unrelated changes; target material test is an untracked shared file. |
| Focused instructions/progress/schema/fixture reads | Read-only | Confirmed target anyOf shape, actual JSON Schema validator, neutral registered-block fixture, source-menu key mapping, and exact V3 evidence contract. |
| Test/build execution | Not run by assignment | Root owns serial RED verification. |

## Decisions

- Keep the schema contract anyOf-capable: issued object/action keys and syntactically permitted local keys when the corresponding kind is requested; measures/unknown refs remain invalid.
- Use `root$defs` when validating individual `targets.items` through the actual JSON Schema implementation, avoiding schema-tree shape assumptions.
- Invoke the proposed package-private `resolveIssuedUnit` by reflection, so the missing seam is a behavior RED without production/test compile coupling.
- Treat source-menu `shortKey` as the issued resolver key, separate from candidate short keys; receipt `sourceKey` preserves the issued key while `sourceBasisKey` preserves the source-menu basis key.

## Blockers

- None for the bounded test-authoring scope. Declaration-use closure and fresh Reader/overlay consumer coverage remain separate root work.

## Exact next action

- Root runs the four exact selectors serially, then implements/fixes only behavior failures and adds the separate declaration-use consumer coverage.

## Resume checks

- Do not edit production/resources, run tests/builds, invoke models, read business raw data, or spawn subagents.

## Plan closeout destinations

- Durable decisions: T3 evidence contract in design section A.
- Remaining issues: declaration-use closure remains separate.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/v3-unit-evidence-tests.md` and root's focused run output.
