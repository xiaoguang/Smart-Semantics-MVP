# Progress: Step 5 analysis-source basis gate GREEN

- Status: IMPLEMENTED_PENDING_PARENT_TARGETED_TEST
- Agent role: focused production implementation
- Scope: `SourceAnalysisExecution` and this progress record only; no test edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Current branch: `codex/source-preparation`
- Fixed boundary: no customer-source scan, JDT, Activity, Process, or model calls

## Implemented seams

Added package-visible:

```java
requireAnalysisSourceBasis(
    SelectedSourceBasis expected,
    PersistedAnalysisRunRequest persistedRequest,
    AnalysisRunOutput persistedOutput,
    Supplier<SelectedSourceBasis> freshActualSupplier)
```

It rejects, before reopening the fresh source basis, a non-analysis request, a missing or
mismatched request basis, or a missing or mismatched output basis. Only after those saved
values agree does it invoke the supplied fresh reopen exactly once and verify it with
`SourceBasisGuard`.

Added package-visible:

```java
reopenConfiguredSelectedSourceBasis(
    RepositoryRunConfiguration configuration,
    RunStoreHandle store)
```

- `PREPARED_SOURCE` opens only the configured preparation run ID, verifies its persisted request
  kind, reopens its output, then reopens the named canonical preparation report through the input
  artifact registry and the configured prepared-source archive. It delegates readiness,
  checkpoint and basis verification to `reopenPreparedSelection`.
- `LEGACY_REGISTRATION` fresh-reopens only the configured registration ID and projects a
  `COMPLETE_CAPTURE` basis. It does not derive a bounded scope from a material/state file.
- Missing selection, missing run/output/report, wrong request kind, corrupted reopened source or
  any identifier mismatch fails closed.

Added package-visible:

```java
requireConfiguredAnalysisSourceBasis(
    RepositoryRunConfiguration configuration,
    RunStoreHandle store,
    AnalysisRunId analysisRunId)
```

It first reopens the source selected by the v4 configuration, then reopens the exact persisted
analysis request and output for `analysisRunId`. A missing output fails closed. It delegates the
configured/persisted/fresh three-way comparison to `requireAnalysisSourceBasis`, with a second
fresh configured reopen as that method's supplier. It returns the verified expected basis and
does not initialize a Provider, JDT session, or any activity/process consumer.

## Intentionally not changed

- No production execution entry point is wired to this seam yet; the parent task owns that
  subsequent consumer integration.
- No Provider, JDT, Activity, or Process initialization order is changed.
- No test or Maven command was run by this implementation task.

## Verification

| Check | Result |
| --- | --- |
| `git diff --check` | passed for this production file |
| Targeted test | pending parent run |
| Maven | intentionally not run in this task |

## Next action

Run `SourceAnalysisExecutionPreparedSourceSelectionTest` and
`SourceAnalysisExecutionAnalysisSourceBasisGateTest` as the parent-owned targeted GREEN
verification, then wire the verified gate into the actual Step05/Activity/Process entry points.
