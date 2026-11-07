# Progress: source-preparation Step 5 real source-basis gate tests

- Status: RED_CONTRACT_WRITTEN_NOT_RUN
- Agent role: focused Step 5 source-selection tests
- Scope: test code and this progress record only; no production edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Fixed boundary: offline temporary fixtures only; no customer-source scan, JDT, Activity, Process, or model calls

## Tests added

`src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionPreparedSourceSelectionTest.java`
contains two focused contracts:

1. A `PREPARED_SOURCE` selector parsed as `repository-run-config-v4` names one run. A real `SourcePreparationPublisher` writes its four-file publication to the canonical filesystem store; `SourcePreparationReader` fresh-reopens that report; the expected result is the `SelectedSourceBasisProjector` projection of that saved result, and the output checkpoint must be the same report.
2. A canonical preparation that reopens as `NEEDS_DECISION` cannot be projected into a selected basis; it must fail with `SOURCE_PREPARATION_NOT_READY`.

The tests express a missing package-private seam by reflection:
`SourceAnalysisExecution.reopenPreparedSelection(SourceSelection, AnalysisRunOutput, Supplier<SavedSourcePreparation>)`.
It must verify that the selected preparation run matches the output owner, the output carries a usable prepared-source basis, the fresh report belongs to the output checkpoint, and the projected fresh basis equals the output basis.

## Expected RED and limits

- Static inspection found no `reopenPreparedSelection` method in `SourceAnalysisExecution`; running the exact test should fail at the assertion identifying that missing seam. Maven was intentionally not run at the parent agent's direction, so RED has not been observed in execution.
- The existing `SourceAnalysisExecutionSourceBasisAdmissionTest` separately covers the generic mismatch-before-consumer-initialization ordering seam. This focused file does not duplicate that fixture.
- Deferred test coverage for the next pass: wrong selected run, output checkpoint versus reopened-report mismatch, damaged canonical checkpoint, and direct integration of the configured source selection with provider/JDT/Activity initialization counters.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionPreparedSourceSelectionTest.java`
- `progress/source-preparation-step5-real-gate-tests.md`

## Verification

- Read the scoped `AGENTS.md`, source-preparation README/contracts, and current preparation reader, basis projector, configuration, and Step 5 tests.
- Inspected the production source and confirmed the resolver seam is absent.
- No Maven or other build/test command was run, as requested by the parent task.
