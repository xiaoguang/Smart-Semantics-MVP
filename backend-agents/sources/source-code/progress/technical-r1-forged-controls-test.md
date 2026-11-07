# Progress: legacy same-run controls mismatch regression

- Status: IN_PROGRESS
- Agent role: direct Step03 source/control admission test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: retain the historical same-run Step03 controls-mismatch guard without presenting it as evidence for the new technical R1/R0 cross-run contract.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: `ProgramGraphsPublicFixture` self-owned predecessor publications and a counting fake Java session; no production changes or real JDT execution.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared dirty source-code checkout; unrelated changes preserved.

## Completed

- Renamed the selector to `ProgramGraphsSelectedEntryExecutionTest#legacySameRunRejectsMismatchedControlsBeforeReadingOrCollectingTheJavaCatalog` and changed its local variable names to avoid implying an R1 control.
- Coverage inspection found historical payload/upstream tampering checks but no direct same-run caller-control mismatch check; this regression remains distinct.
- Corrected `docs/modules/technical-analysis/cli-and-runtime.md` to state that the test is legacy same-run only and that a true v3 cross-run negative awaits the technical producer/reader seam.

## Current state

- Renamed test has not been run or test-compiled. No Maven run was authorized for it in this task.
- No production code was modified. The test does not claim R1 cross-run acceptance.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/graph/ProgramGraphsSelectedEntryExecutionTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-r1-forged-controls-test.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| scoped `git diff --check` | pending | Run after the current documentation/test edits; no Maven required for this check. |
| `-Dtest=ProgramGraphsSelectedEntryExecutionTest#legacySameRunRejectsMismatchedControlsBeforeReadingOrCollectingTheJavaCatalog` | not run | This legacy regression was renamed only; the new v3 cross-run R1 negative is deferred until its producer/reader seam exists. |

## Decisions

- Keep the assertion at the existing old same-run `ProgramGraphsExecution` seam and name its limited scope directly.
- Do not reuse this test as proof for a new R1 cross-run controls guard.

## Blockers

- The true R1 cross-run guard cannot be tested until the technical v3 producer/reader seam is available; root asked not to run this legacy selector now.

## Exact next action

- Preserve this regression as a legacy same-run guard. Add the separately named cross-run negative only after the v3 producer/reader seam is available and root authorizes its selector.

## Plan closeout destinations

- Durable scope wording: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining implementation work: root/Terra owns the distinct v3 R1 cross-run production guard.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
