# Progress: Step 5 configured prepared-source gate tests

- Status: RED_CONTRACT_WRITTEN_NOT_RUN
- Scope: focused tests and this progress record; no production edits and no Maven
- Boundary: temporary canonical run-store fixtures only; no repository scanning, JDT, Activity, Process, or model execution

## Contract covered

`SourceAnalysisExecutionPreparedSourceSelectionTest` now checks the configured v4 path:

- A `PREPARED_SOURCE` configuration names a persisted source-preparation run. The gate must reopen that run's request and output from the supplied `RunStoreHandle`, reopen the report with the canonical `SourcePreparationReader`, and return the projected basis for the named run.
- An exact configured run with `NEEDS_DECISION` output is rejected. A configuration naming a run absent from the store is also rejected; the gate must not infer a basis from another available report.

The test expects a package-visible `SourceAnalysisExecution.reopenConfiguredSelectedSourceBasis(RepositoryRunConfiguration, RunStoreHandle)` seam. It invokes the seam by reflection so the missing production seam produces an assertion failure rather than a test compile error. The existing `reopenPreparedSelection` test remains the lower-level contract for matching a selected run, output, checkpoint and freshly reopened report.

## Fixture and verification

- The existing publisher fixture now queues a real `SOURCE_PREPARATION` run first, publishes under its allocated run ID, and persists the corresponding readiness output. The config fixture reuses the complete v4 configuration builder and points to the same run store, archive workspace and source-preparation policy registry.
- Static inspection confirms `SourceAnalysisExecution` has the lower-level `reopenPreparedSelection` seam but no configured-run resolver yet.
- Maven was explicitly excluded and was not run; therefore RED has not been observed by test execution.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionPreparedSourceSelectionTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/RepositoryRunConfigurationSourceBasisTest.java` (exposes the existing v4 config fixture to this package's test)
- `progress/source-preparation-step5-configured-source-gate-tests.md`

## Expected next step

Wire the configured gate to reopen the selected run request/output, enforce `SOURCE_PREPARATION` and `READY`/`READY_WITH_EXCLUSIONS`, then reopen the output checkpoint through `SourcePreparationReader`. Run only this focused test after the parent permits Maven verification.
