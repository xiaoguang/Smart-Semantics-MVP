# Progress: Step 5 analysis-source basis gate tests

- Status: RED_CONTRACT_WRITTEN_NOT_RUN
- Agent role: focused Step 5 test author
- Scope: one independent test class and this progress record; no production edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Current branch: `codex/source-preparation`
- Fixed boundary: temporary filesystem fixtures only; no customer-source scan, JDT, Activity, Process, or model calls

## Completed

- Read the scoped `AGENTS.md`, `AnalysisRunRequest`, `AnalysisRunOutput`, `SelectedSourceBasisProjector`, `SourceBasisGuard`, current prepared-selection tests, and `RunStoreBootstrap` persistence APIs.
- Added an independent contract test for `SourceAnalysisExecution.requireAnalysisSourceBasis(expected, persistedRequest, persistedOutput, freshActualSupplier)`.
- Test fixtures use `RunStoreBootstrap` to queue, transition, persist, and freshly reopen analysis run requests and outputs. The valid case asserts request wire v3 and output wire v7.
- Covered matching three-way basis admission, missing request basis, missing output basis, a mismatched output basis, and a fresh upstream mismatch. The actual-upstream supplier is asserted exactly once on success and on fresh-upstream mismatch.
- Composed the new source-basis check with the existing admission seam to assert a mismatch leaves model Provider, Activity projector, and JDT initialization counters at zero.

## Current state

The intended package-private seam is absent in the production source as inspected before writing. The test invokes it by reflection so the intended failure is an assertion naming the missing seam rather than a compile error. A wrong output-basis object is passed adversarially beside a persisted request; the canonical run store itself prevents persisting a request/output mismatch.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionAnalysisSourceBasisGateTest.java`
- `progress/source-preparation-step5-analysis-source-gate-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Static source inspection | PASS | Confirmed v3 request and v7 output codecs and canonical store write/reopen contract |
| `git diff --check` | NOT RUN | No formatting/check command run under this task |
| Maven / test execution | NOT RUN | Parent explicitly requested RED tests only, no Maven |

## Decisions

- The test persists and reopens the request/output pair through `RunStoreBootstrap`; it does not mock persistence.
- The positive and fresh-upstream-mismatch paths verify that the upstream supplier executes exactly once.
- Existing admission-order tests cover provider/activity/JDT initialization ordering; this class owns the stricter persisted request/output/upstream three-way comparison.

## Blockers

- RED has not been observed by running the test, as required by the assigned scope.

## Exact next action

Have the parent production implementation add the package-private `requireAnalysisSourceBasis` seam, then run only this test class in the parent-approved targeted test pass.

## Resume checks

- Confirm the test and production seam remain present.
- Confirm no Maven command was run under this task.

## Plan closeout destinations

- Durable decisions: source basis gate contract in the Step 5 implementation/design.
- Remaining issues: report whether the new gate is actually wired before provider/JDT initialization.
- Verification and output references: this progress record and the direct Step 5 targeted test result.
