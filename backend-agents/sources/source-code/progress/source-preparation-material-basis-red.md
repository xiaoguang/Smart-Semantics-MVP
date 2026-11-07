# Source preparation material-basis RED

## Scope

This RED task checks whether a configured `PREPARED_SOURCE` basis is compared with provenance carried by the actual Step 05 reading material or historical M10 checkpoint. It does not modify production code and does not run Maven.

## Current code evidence

- `SourceAnalysisExecution.requireConfiguredAnalysisSourceBasis` compares the configured basis with the persisted analysis request, persisted run output, and a fresh reopen of the configured source.
- `verifyConfiguredStep05Source` and `verifyConfiguredMaterialSource` then pass only the material state's `sourceRunId` to that run-level check.
- Step 05 material has a `CodeReadingMaterialSet.Header.sourceSnapshotId`; prepared-source provenance is not represented in the material state v4 contract. M10 state v3 similarly records the run and M10 checkpoint, not a prepared-source reference.
- Therefore a bound analysis request/output alone does not establish that the referenced historical Step 05/M10 payload carries the exact configured prepared-source provenance. The actual material must either expose and match that provenance, or be rejected.

## RED assertions added

File: `src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionPreparedSourceSelectionTest.java`

- `step05SourceVerificationRejectsBoundRunWhenMaterialHasNoPreparedSourceProvenance`
- `materialSourceVerificationRejectsBoundRunWhenM10HasNoPreparedSourceProvenance`
- `legacyProcessExecutionRejectsUnboundCatalogBeforeCheckingModelConfiguration`

Both fixtures first assert that the source run request and output claim the configured prepared basis. Their saved Step 05/M10 state has no prepared-source provenance. The expected result is `SOURCE_BASIS_MISMATCH`; current verification is expected to fail these assertions because it returns the run-level basis without checking the material provenance.

The v3 process-entry fixture persists a source run and Activity batch with the configured prepared basis, plus a catalog batch whose request/output are unbound. It intentionally omits model-job configuration. The expected result is `SOURCE_BASIS_NOT_BOUND` for the catalog input before model configuration is examined. Current v3 `executeBusinessProcesses` checks the source and Activity batch but skips `catalogFromModelBatchId`, so it is expected to reach `requireModelJobsForExecution()` and fail with the unrelated configuration error.

## Verification status

- Scoped `AGENTS.md` and the source-basis/configuration tests were read.
- The parent implementation added a material-provenance guard after the initial RED was recorded. The parent reports that the two prepared-source provenance assertions now pass; this agent did not change production code or run Maven.
- The v3 entry test fixture initially used `module-artifact-root:<hash>`, which is invalid. The canonical `ModuleArtifactRoot` grammar is `module-root:<64 lowercase hex>`; the fixture has been corrected to that form.
- The v3 test is intended to distinguish the missing catalog-basis preflight from missing model configuration. For a prepared-source selection, the historical M10 provenance guard also correctly rejects the old state. The parent is moving basis preflight ahead of material-provenance rejection so the requested catalog failure is observable first. This agent did not run Maven, so the corrected test remains unverified here.
- No Maven command, source scan, or model call was run by this agent.
