# Step 5 material consumer basis gate implementation

- Status: IMPLEMENTED_AWAITING_PARENT_TARGETED_TEST
- Agent role: Terra/xhigh implementation
- Scope: `SourceAnalysisExecution.java` only, plus this handoff record
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Branch: `codex/source-preparation`

## Change

`verifyConfiguredStep05Source` and `verifyConfiguredMaterialSource` now return
`SelectedSourceBasis`.

- With a v4 `sourceSelection`, either method delegates immediately to
  `requireConfiguredAnalysisSourceBasis(configuration, store, state.sourceRunId())` and returns
  that basis. This branch performs no `LocalGitSourceRegistry` construction.
- With historical v2/v3 configuration (`sourceSelection == null`), both methods retain the prior
  Git-capture validation unchanged and return `null` after successful validation. Existing callers
  may ignore the return value without source changes.

## Verification

- Maven: intentionally not run; the parent owns the targeted RED/GREEN test execution.
- `git diff --check`: to be run by the parent after integrating concurrent edits.

## Handoff

The direct consumer contract should now pass once the parent runs
`SourceAnalysisExecutionPreparedSourceSelectionTest`. This change does not yet reorder every model
entry point ahead of provider initialization; that remains the next Step 5 integration task.
