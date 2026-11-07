# Progress: source-preparation model-batch basis tests

- Status: RED_CONTRACT_WRITTEN_NOT_RUN
- Agent role: focused source-basis test author
- Model: GPT-6
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: focused test addition and this progress file only; no production edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Approved inputs: prepared selected-source basis contracts and coordinator output shapes
- Current branch/worktree: shared target checkout; existing changes preserved

## Completed

- Reused existing batch request coverage in `ConfiguredSourceAnalysisRuntimeTest`:
  - `modelBatchPreservesPreparedV3BasisAndAllInputsExceptOutputPolicy`
  - `modelBatchBindsExplicitPreparedBasisToLegacyV2RequestAndPersistsRequestV3`
- Confirmed existing mismatch rejection coverage in
  `SourcePreparationRunOutputTest.rejectsAnalysisOutputWhenItsV7BasisDiffersFromTheSavedRequestBasis`.
- Added `coordinatorOutputHelperAttachesPreparedBasisAndPreservesHistoricalActivityAndProcessShapes`
  for the missing optional-basis wrapper contract. It exercises legal Step05 Activity and Process
  output shapes, expecting a null basis to preserve the original shape and a prepared basis to
  produce the equivalent of `AnalysisRunOutput.analysisV7`.
- The test resolves the proposed package-visible seam reflectively so absence of
  `SourceAnalysisExecution.withSelectedSourceBasis(AnalysisRunOutput, SelectedSourceBasis)` is a
  clear RED assertion rather than a compile-time failure.

## Current state

- Production helper is absent in the inspected source; the new test is expected to fail until the
  production owner adds the package-visible wrapper.
- Existing request persistence and store mismatch tests already cover the other two contracts, so
  this test-only change avoids duplicating them.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/ConfiguredSourceAnalysisRuntimeTest.java`
- `progress/source-preparation-batch-basis-tests.md`

## Verification

| Command | Result | Key output |
|---|---|---|
| Maven / test execution | NOT RUN, as assigned | — |
| `git diff --check` | PASS | No whitespace errors |
| Helper source scan | PASS | Helper is absent from production source, as expected for the RED contract |

## Decisions

- Keep this work to tests and its progress handoff; do not modify production or run Maven.
- Use `withSelectedSourceBasis` as the package-visible coordinator seam name in the RED contract.

## Blockers

- The contract remains intentionally RED until production introduces the helper.

## Exact next action

Run static diff checks, then hand this test contract to the production owner for the minimal helper.

## Resume checks

- Confirm the new helper still returns the unchanged historical shape for a null basis.
- Confirm non-null basis wrapping uses `AnalysisRunOutput.analysisV7` for both coordinator shape kinds.
- Keep Maven/test command count at zero for this subtask.

## Plan closeout destinations

- Durable decisions: source-preparation Step 5 plan and the owning analysis runtime design.
- Remaining issues: implement the optional coordinator output wrapper.
- Verification and output references: this progress file and the focused runtime test above.
