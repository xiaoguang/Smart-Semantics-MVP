# Progress: configured analysis source-basis binding tests

- Status: RED_CONTRACT_WRITTEN_NOT_RUN
- Agent role: focused source-basis test author
- Scope: test code plus this progress file only; no production edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Fixed boundary: temporary canonical-store fixtures only; no customer-source scan, JDT, Activity, process, or model calls

## Completed

- Added three focused cases to `SourceAnalysisExecutionPreparedSourceSelectionTest` for the next source-basis gate seam:
  1. a v4 configuration naming a ready preparation accepts a separately persisted analysis request v3 and output v7 when both bind to the same projected basis;
  2. the same configured source rejects a historical analysis request/output pair with no basis;
  3. the configured preparation rejects an analysis request/output pair bound to another freshly projected preparation basis.
- The fixtures publish and reopen actual temporary canonical preparation artifacts, then persist a distinct analysis run in the same run store. No model or JDT is initialized.
- Tests call the requested package-static seam by reflection so the RED is reported as a clear assertion if the method is absent.

## Verification

| Check | Result |
|---|---|
| Static fixture inspection | PASS |
| Maven / test execution | NOT RUN, as assigned |
| Production code changed | NO |

## Exact next action

The production owner should implement `SourceAnalysisExecution.requireConfiguredAnalysisSourceBasis(RepositoryRunConfiguration, RunStoreHandle, AnalysisRunId)` and then run this test class as part of the targeted RED/GREEN pass.

## Resume checks

- Confirm the seam exists and the three cases are still present.
- Confirm the task's Maven command count remains zero.
