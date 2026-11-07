# Progress: historical material provenance GREEN

- Status: IMPLEMENTED_PENDING_PARENT_TARGETED_TEST
- Agent role: focused production implementation
- Scope: `SourceAnalysisExecution` and this progress record only; no test or documentation edits and no Maven

## Implemented boundary

The v4 Step05 and v3 M10 consumer gates now do two distinct checks when a
configuration selects a source:

1. `requireConfiguredAnalysisSourceBasis` first proves the saved analysis
   request and run output are bound to the exact selected source. An old
   unbound analysis record still fails first with `SOURCE_BASIS_NOT_BOUND`.
2. `requireMaterialProvenance` then rejects a prepared-source basis with
   `SOURCE_BASIS_MISMATCH`. The existing v4/v3 material-state contracts do
   not contain a `PreparedSourceReference` or effective exclusions, so their
   material payload cannot be strictly projected back to the chosen prepared
   source. A matching source-run declaration is deliberately insufficient.

`LEGACY_REGISTRATION` keeps its existing behavior: after the exact legacy
run/capture basis check it is returned unchanged, because this change only
closes the prepared-source provenance gap.

The rejection happens inside `verifyConfiguredStep05Source` and
`verifyConfiguredMaterialSource`, both before their callers obtain model
configuration or material checkpoints.

## Follow-up: legacy M10 process catalog gate

The v3 `executeBusinessProcesses` prepared/selected-source branch now resolves
the configured basis once, then gates distinct persisted runs in this exact
order before it reads model configuration:

1. the M10 source run;
2. the requested Activity batch;
3. the optional reuse batch; and
4. the optional catalog batch.

`requireSavedAnalysisRunBasis` deduplicates only repeated run IDs, so a source
run reused as an Activity batch is not reopened twice. It delegates to the
same request/output basis contract, preserving `SOURCE_BASIS_NOT_BOUND` for an
unbound catalog. Only after every required run has passed does the branch call
`requireMaterialProvenance`; prepared selections of historical M10 still fail
with `SOURCE_BASIS_MISMATCH` because the material itself has no prepared-source
provenance. The `sourceSelection == null` historical behavior is left on its
previous verification path.

## Verification

| Check | Result |
| --- | --- |
| Focused RED expectations inspected | The two prepared-source material tests require `SOURCE_BASIS_MISMATCH`; their old-unbound controls require `SOURCE_BASIS_NOT_BOUND`. The legacy process RED requires an unbound catalog to fail with `SOURCE_BASIS_NOT_BOUND` before missing model configuration. |
| `git diff --check` | pending parent test slot |
| Maven | intentionally not run; parent reserved the targeted test execution |
