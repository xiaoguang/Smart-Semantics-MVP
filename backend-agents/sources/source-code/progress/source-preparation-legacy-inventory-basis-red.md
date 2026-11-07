# Progress: legacy inventory source basis RED

- Status: GREEN_INTEGRATED（原RED合同已由生产实现满足；步骤5/8整体仍未验收关闭）
- Agent role: focused test author
- Model: GPT-6 Sol / xhigh
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: add RED contracts for metadata-only Step01 identity reopening and legacy inventory basis comparison; no production edits, no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, source-selection consumer gate
- Approved inputs: existing local Git and VerifiedSourceInventory fixtures; test-only reflection seams may name the required future production interface
- Current branch/worktree: shared `codex/source-preparation` worktree

## Completed

- Inspected `PersistedVerifiedSourceTextReader`, its Git registry boundary, the source-basis projector, and the existing execution gate seam.
- Confirmed current text reopening reads each analyzable blob, while the legacy configured-source branch independently projects the registration with a hard-coded complete-capture scope.
- Agreed with the parent on a metadata-only identity contract: `reopenIdentity(VerifiedSourceInventoryReference)` returning registration reference, snapshot identity, and `InventoryScope`.
- Added three reader contracts: identity reopening succeeds after deleting the source blob; crossed source-registration identity is rejected; crossed snapshot identity is rejected.
- Added two execution-gate contracts: a saved `LEGACY_CAPTURE_V1` basis rejects a different independently reopened Step01 basis with `SOURCE_BASIS_MISMATCH`, while an equal capture and scope passes.
- Production now exposes `PersistedVerifiedSourceTextReader.reopenIdentity`, reopens the Step01 publication/registration/capture/snapshot/scope metadata without reading source blobs, and projects the actual legacy basis from the inventory publication referenced by Step05/M10 material. A focused root run reported 25/25 for the legacy additions; the M10 receipt/state follow-up reported 31/31 with two new cases. The earlier broader targeted source-preparation run was 152/152 before these additions.

## Current state

- Reader tests invoke the now implemented metadata-only seam reflectively; the crossed registration/snapshot contracts are no longer expected RED.
- Execution-gate cases exercise `requireAnalysisSourceBasis` with persisted request/output fixtures and independently reopened Step01 identity. Legacy match remains allowed; a mismatch fails before downstream consumption. These results do not prove prepared provenance for historical Step05/M10 material.

## Changed files

- `progress/source-preparation-legacy-inventory-basis-red.md`
- `src/test/java/org/sourceanalysis/app/analysis/inventory/PersistedVerifiedSourceTextReaderTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionAnalysisSourceBasisGateTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | PASS | Existing shared worktree changes preserved |
| `git diff --check` | PASS | No whitespace errors in tracked diffs |
| This test author's Maven / tests | NOT RUN | Explicitly excluded by the original test-author task |
| Parent prior focused run | PASS, 25/25 (reported) | Includes legacy identity/gate additions; command/output retained by parent, not rerun in this documentation task |
| Parent M10 link-focused follow-up | PASS, 31/31 (reported) | Includes two new receipt/state upstream-link cases; final 164-test run and quality checks remain pending |
| Parent earlier targeted source-preparation run | PASS, 152/152 (reported) | Predates final legacy additions and is not the final full rerun |

## Decisions

- Metadata-only behavior is proven by deleting the registered text blob before identity reopening; the reopen must still return registration, snapshot, and scope.
- Step01 registration and verified snapshot from two real fixture captures must be rejected when cross-wired.
- Execution admission compares persisted expected legacy basis with a basis projected from independently reopened Step01 identity; capture/scope mismatch requires `SOURCE_BASIS_MISMATCH`.

## Blockers

- The metadata-only reader and LEGACY actual-basis gate are implemented. The separate M10 receipt `upstreamArtifacts` versus state `businessFlows` payload-ref check is now implemented and passed in the root's 31/31 focused run, including two new cases. Final Step 8 acceptance remains pending the 164-test run and quality checks.

## Exact next action

Parent runs the final 164 directly related tests and quality checks, then records actual commands and counts in the owning execution progress. Preserve this record as the original RED-to-GREEN handoff until whole-plan closeout.

## Resume checks

- Confirm no production files were changed by this agent; existing shared production edits remain untouched.
- Confirm no Maven command, source scan, or model call was run by this agent.

## Plan closeout destinations

- Durable decisions: source-preparation contracts and downstream-gate docs.
- Remaining issues: parent execution owner.
- Verification and output references: this progress file and owning plan delivery record.
