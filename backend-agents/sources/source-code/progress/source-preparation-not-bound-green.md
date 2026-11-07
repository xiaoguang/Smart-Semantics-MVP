# Progress: configured prepared-source missing basis GREEN

- Status: IMPLEMENTED_PENDING_PARENT_TARGETED_TEST
- Agent role: focused production implementation
- Scope: `SourceAnalysisExecution` and this progress record only; no test edits and no Maven

## Implemented boundary

`requireAnalysisSourceBasis` now reads the persisted analysis request and output source bases
before calling `SourceBasisGuard`. If either persisted value is absent, it fails with
`IllegalArgumentException("SOURCE_BASIS_NOT_BOUND")`, matching the `SourceBasisGuard` admission
contract.

The existing `SourceBasisGuard` checks still compare every non-null persisted basis and the
freshly reopened basis with the configured basis, so differing bases continue to fail with
`SOURCE_BASIS_MISMATCH`.

This makes both configured consumer gates—`verifyConfiguredStep05Source` for v4 state and
`verifyConfiguredMaterialSource` for v3 state—report historical unbound analysis request/output
records as `SOURCE_BASIS_NOT_BOUND` through their shared gate.

## Verification

| Check | Result |
| --- | --- |
| `git diff --check` | passed |
| `SourceAnalysisExecutionPreparedSourceSelectionTest` | parent-run failure identified the exception-type contract; retest pending |
| Maven | intentionally not run |
