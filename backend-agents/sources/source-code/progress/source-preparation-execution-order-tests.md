# Progress: Step 5 formal Activity source-basis execution order RED

- Status: RED_OBSERVED
- Scope: one formal Activity execution-entry test and this progress record; no production edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Fixture boundary: temporary canonical prepared-source publication and run-store records only; no JDT, Activity/Process model call, or customer-source scan

## Test added

`SourceAnalysisExecutionPreparedSourceSelectionTest.activityExecutionRejectsUnboundPreparedSourceBeforeModelConfigurationValidation` calls the package-level formal entry `SourceAnalysisExecution.executeActivities(...)`. Its `repository-run-config-v4` selects a freshly published, READY prepared-source run. A v4 materials state points to an older analysis request/output persisted without `selectedSourceBasis`; the test confirms the request is `analysis-run-request-v2`, the legacy reading-material output is present, and both typed basis fields are null. The model jobs section is deliberately absent from this otherwise loadable configuration.

The entry is required to reject with `SOURCE_BASIS_NOT_BOUND` before checking model execution configuration. This keeps the case narrow to one Activity entry and checks the ordering by observable error code.

## Expected RED and verification

- Static inspection confirms the current `executeActivities` path calls `requireModelJobsForExecution()` before dispatching to `executeStep05Activities`, while configured prepared-source verification occurs later. Since the fixture omits model jobs, current behavior is therefore `CONFIGURATION_INVALID`; the new assertion expects `SOURCE_BASIS_NOT_BOUND`.
- The root agent ran the one targeted test after correcting the fixture run identity to hexadecimal. Exact command:
  `JAVA_HOME=/usr/local/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home mvn -o -t .mvn/toolchains.local.xml '-Dtest=SourceAnalysisExecutionPreparedSourceSelectionTest#activityExecutionRejectsUnboundPreparedSourceBeforeModelConfigurationValidation' test`
- Observed result: `Tests run: 1, Failures: 1`. The assertion expected `SOURCE_BASIS_NOT_BOUND`; actual was `CONFIGURATION_INVALID`, with the stack at `RepositoryRunConfiguration.requireModelJobsForExecution` then `SourceAnalysisExecution.executeActivities:692`. This is the intended RED for the ordering defect. This delegated agent did not run Maven.
- No whitespace diagnostics were emitted by `git diff --no-index --check` for the test and progress record; source-level inspection confirmed the target ordering.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionPreparedSourceSelectionTest.java`
- `progress/source-preparation-execution-order-tests.md`
