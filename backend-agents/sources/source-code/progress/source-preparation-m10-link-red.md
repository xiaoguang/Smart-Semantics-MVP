# Progress: M10 checkpoint-to-BusinessFlows link tests

- Status: COMPLETE
- Agent role: Test-only RED contract
- Model: Terra/xhigh
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: Add focused tests proving the state BusinessFlows publication matches upstream semantic artifact references in the actual reopened M10 receipt before new material consumption. No production edits, durable design edits, or Maven execution by this agent.
- Owning plan: Source preparation and legacy material-basis implementation.
- Approved inputs: Existing historical M10 fixture and canonical Step/Module artifact interfaces.
- Current branch/worktree: Shared formal `source-code` checkout; concurrent changes preserved.

## Completed

- Added `consumerReopenRejectsM10LinkedToDifferentSameRunBusinessFlowsPublication`: v3 state points to another valid BusinessFlows publication in the same run while the reopened M10 receipt remains linked to the original publication; expects `BUSINESS_MATERIAL_CHECKPOINT_INVALID`.
- Added `consumerReopenAcceptsTheExactBusinessFlowsPublicationLinkedByM10Receipt`: exact M10-to-BusinessFlows upstream link is accepted.
- Tests exercise the agreed package-visible `RepositoryRunStateV3.verifyMaterialLink(SavedState, CanonicalAnalysisStepArtifactStore, CanonicalModuleArtifactStore)` seam. State linkage is changed only after a valid v3 export and the state basis hash is recomputed, so rejection concerns the actual M10 receipt link rather than state-file self-integrity.
- Parent/production agent confirmed the source admission path invokes the helper before model configuration is loaded.

## Current state

- Test task complete. Production behavior was implemented by the parent/production agent, not by this agent.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/MaterialCheckpointStateV3Test.java`
- `progress/source-preparation-m10-link-red.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check -- src/test/java/org/sourceanalysis/app/adapter/cli/MaterialCheckpointStateV3Test.java progress/source-preparation-m10-link-red.md` | Passed | No whitespace errors. |
| Parent-run focused `MaterialCheckpointStateV3Test` | Passed, reported by parent | 31/31 tests passed. This agent did not invoke Maven. |

## Decisions

- Reused the historical M10 payload/checkpoint fixture and provided test-store views with two valid same-run BusinessFlows publications and the M10 receipt's upstream artifact reference.
- Kept this focused at the package-visible validation seam instead of constructing another complete CLI/provider runtime fixture.

## Blockers

- None.

## Exact next action

- None; report the test names and evidence to the parent.

## Resume checks

- Confirm this task changed no production or durable design file.
- Parent owns broader test execution and integration.

## Plan closeout destinations

- Durable decisions: none beyond the tested M10-to-BusinessFlows identity contract.
- Remaining issues: broader consumer coverage belongs to the parent implementation/acceptance work.
- Verification and output references: `MaterialCheckpointStateV3Test` and the parent-reported 31/31 passing result.
