# Source-preparation identity and read-closure tests

- Status: IN_PROGRESS
- Owner: test-only subagent
- Scope: TOCTOU protection between persisted pre-queue preparation inputs and captured tool identity; real revision/read-only closure tests. No production edits and no Maven execution by this agent.
- Checkout: `codex/source-preparation`, shared dirty checkout.

## Current tests

- `SourcePreparationRevisionTest.rejectsCaptureWhenQueuedPreparationInputsDifferFromCapturedToolIdentity` creates real six-reference v3 request bytes in the run store, fresh-reopens `sourcePreparationInputs()` from that queued run, changes the injected trusted-Git version deterministically between queue and capture, and expects the service to reject with `SOURCE_PREPARATION_INPUTS_CHANGED`. The fixture also proves source capture was reached and canonical store/archive trees were not installed after mismatch.
- `SourcePreparationRevisionTest.offlineExclusionMakesGoodInheritedFileReadableAndLeavesProblemBaseUnchanged` creates a real NEW partial publication with an injected read failure for `Broken.java`, removes the live source, derives an offline exclusion, and checks the fresh prepared text view contains only `Good.java` while the original saved report/blob remains unchanged.
- `SourcePreparationRevisionTest` adds a path-specific open-input failure to its counted directory adapter so the issue fixture is deterministic and independent of filesystem permissions.

## Verification and handoff

- No Maven/test command was run by this agent; root owns the build slot.
- Static inspection only. The TOCTOU test intentionally targets the newly frozen three-argument `SourcePreparationService.prepare(runId, request, expectedFromPersistedRunInputs)` seam and should fail compilation until that service overload exists. The Step8 closure test uses existing real stores, publisher, reader, archive, service, and `PreparedVerifiedSourceTextReader`.
- Notify root with the `SourcePreparationRevisionTest` selector once the test source is stable. Do not add Step5 tests until root's next build slot/consumer seams are coordinated.

## Pending

- Root requested a Step5 direct consumer matrix in `SourceExclusionConsumerContractTest`; await fixture/API alignment after the TOCTOU/closure selector.
- Root also requested a later UNKNOWN-subtree exclusion RED: explicit directory exclusion may yield `READY_WITH_EXCLUSIONS` while preserving unknown physical count; file exclusion of the same UNKNOWN scope must fail without a new formal version. Defer until the current two-test selector has run.
