# Progress: Affected task private scope contract tests

- Status: COMPLETE
- Agent role: Test author for private v16 affected-task selection
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add focused tests only for the private `ScopedBinding.affectedTaskRefs` contract and exact `--affected-task-ref` start parser/bound preparation validation. Do not edit production or run tests/builds.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md`, T2.
- Approved inputs: `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-task-wiring.md`, existing neutral selection/CLI fixtures.
- Current branch/worktree: In-place dirty checkout; preserve concurrent root changes.

## Completed

- Read the affected-task wiring report and progress template.
- Checked targeted status for the existing selection and CLI test files before editing.
- Added canonical `ScopedBinding` affected subset tests using the actual planner fixture; invalid unsorted, duplicate, unknown, and known-but-outside refs are covered.
- Added empty-sentinel assertions for the preserved five- and six-argument constructors.
- Added a direct test of the configured `start` parser's repeatable `--affected-task-ref` option and a separate assertion that artifact-only `--task-ref` keeps its current meaning.
- Wrote the exact configured, executor, publisher, fresh-reader, and partial-prior integration gaps to the report.

## Current state

- Test changes are limited to `OntologyScopedSelectionFreezeTest.java`; production files remain untouched.
- No tests/builds run; root owns serialized compile and RED verification.

## Changed files

- `progress/fresh-affected-task-tests-20261029.md` (this handoff)
- `src/test/java/org/sourceanalysis/app/artifact/OntologyScopedSelectionFreezeTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-task-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short -- <target tests>` | Read only | Existing target test files are untracked in the dirty checkout. |
| Test/build commands | Not run | Root serializes compile/RED verification. |

## Decisions

- Preserve public scope-selection and closure contracts; the affected list is a private filtered stage only.
- Preserve old constructors as empty-list historical sentinel; never infer the full stage in this test helper.
- Avoid fabricating a complete frozen v16 configured runtime fixture when the repository lacks that infrastructure; use direct record/parser contracts and report integration gaps.

## Blockers

- A complete config-v16 runtime fixture is not present in the inspected code, so these tests cannot prove CLI-to-config freeze/reopen, executor filtering, publication, or fresh-reader behavior.

## Exact next action

- Root: run the exact selectors listed in `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-task-tests.md`, then add the versioned configured, executor, Publisher, and fresh-reader proofs.

## Resume checks

- Recheck targeted file status before edits and preserve concurrent root changes.

## Plan closeout destinations

- Durable decisions: T2 owning plan and affected-task wiring report.
- Remaining issues: Config-v16 frozen preparation/reopen, executor filtering, Publisher/Reader subset verification.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-task-tests.md`.
