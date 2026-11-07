# Progress: Ontology Java memory raw retention — 2026-10-26

- Status: COMPLETE
- Agent role: Terra production implementation
- Model: gpt-5.6-terra, normal speed (`service_tier=default`, fast mode disabled)
- Started: 2026-10-26
- Last updated: 2026-10-26
- Scope: Add the already-diagnosed M2 baseline top-level raw-artifact preservation copy only.
- Owning plan: `docs/plans/evidence-ontology-java-memory-thin-remediation.md`
- Approved inputs: The M2 direct-comparison supplement and the root-provided old/raw-only and M2/M3 fixture findings; no customer source or generative input.
- Current branch/worktree: Existing shared worktree; unrelated uncommitted changes are preserved.

## Completed

- Read the source-scoped instructions, the M2 direct-comparison supplement, the raw-retention assignment, and the existing `baselineFromInput` implementation.
- Confirmed the baseline initializes the top-level `rawArtifacts` array through `ensureEffectiveArrays(catalog)` while `addTaskDispositions` only preserves task-local subsets.
- Added one detached copy from `inputValue.rawArtifacts` to the top-level catalog immediately after effective-array initialization.
- Inspected the changed method and ran only a whitespace check; no Java, Maven, test, customer, model, runner, or external command was run.

## Current state

The bounded production correction is complete. The top-level catalog now receives one deep copy of the already validated input raw-artifact array, before candidate/disposition projection. No generation was planned or invoked. Root-owned targeted verification remains pending.

## Changed files

- `progress/ontology-java-memory-raw-retention-20261026.md`
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlay.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No test or runner command authorized | Not run | Root owns all post-edit targeted checks and measurements. |
| Targeted source inspection | Completed | The only production insertion is immediately after `ensureEffectiveArrays(catalog)` in `baselineFromInput`. |

## Decisions

- Preserve top-level raw-artifact order and complete metadata with one `deepCopy` from the detached M2 input snapshot.
- Leave task-level dispositions, exact binding, source checks, root copy budget, public defensive copies, and all tests unchanged.
- Do not move the copy into `addTaskDispositions`, which would create duplicated preservation logic.

## Blockers

None for the bounded edit. Verification is intentionally delegated to the root.

## Exact next action

Root should run the existing raw-only preservation selector and the direct M2/M3 selectors; this assignment must not claim their result.

## Resume checks

- Confirm the only production change is inside `baselineFromInput` after `ensureEffectiveArrays(catalog)`.
- Confirm no runner-owned artifact, test, or unrelated file changed by this assignment.

## Plan closeout destinations

- Durable decisions: M2 direct-comparison supplement in `docs/plans/evidence-ontology-java-memory-thin-remediation.md`.
- Remaining issues: Root must run the existing raw-only and direct M2/M3 selectors.
- Verification and output references: Root-owned fixture receipts under `.workspace/ontology-production-remediation-20261025/verification/`.
