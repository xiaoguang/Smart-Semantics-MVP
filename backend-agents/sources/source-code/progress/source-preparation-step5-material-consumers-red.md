# Step 5 material consumer basis gate tests

- Status: RED_CONTRACT_WRITTEN_NOT_RUN
- Agent role: focused test author
- Scope: two consumer tests and this progress record only; no production edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Step 5
- Branch: `codex/source-preparation`

## Contract added

Extended `SourceAnalysisExecutionPreparedSourceSelectionTest` with two direct consumer contracts:

1. `verifyConfiguredStep05Source` must return the configured prepared-source basis for a v4 Step05 state whose `sourceRunId` points to an analysis run bound to that basis. The same consumer must reject an old analysis run with no basis using `SOURCE_BASIS_NOT_BOUND`.
2. `verifyConfiguredMaterialSource` must do the same for a v3 material state.

Each test reuses the existing real temporary canonical source-preparation fixture and persists its analysis runs through `RunStoreBootstrap`. State fields unrelated to the source-run identity are left empty because the source gate contract must consult only `sourceRunId` before the downstream material-specific checks.

The tests use reflection to call the existing verification method names without requiring production signature changes to compile. The positive assertions require each consumer method to return `SelectedSourceBasis`; the current `void` methods cannot satisfy that contract. The legacy run assertions require the v4 prepared configuration to reject an unbound historical request.

## Current state and verification

- Test source inspection: PASS; exactly two tests added.
- Production source: not modified.
- Maven/test execution: NOT RUN, as assigned.
- Fixture obstacle: none identified by static inspection. Each test uses distinct fixture identities `g` and `h` and the established `publish`, `configuredFor`, and `persistAnalysisRun` helpers.

## Handoff

Implement the consumer checks by resolving `sourceRunId` through `requireConfiguredAnalysisSourceBasis` when configuration v4 selects `PREPARED_SOURCE`, returning the basis. Preserve existing legacy behavior for historical configurations. Then run this test class in the parent-approved targeted test pass.
