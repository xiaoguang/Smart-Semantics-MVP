# Progress: Ontology refinement canonical reader

- Status: IN_PROGRESS
- Agent role: T01 canonical-reader production implementation
- Model: Terra/xhigh, normal
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyArtifactReader` canonical base handoff, current layered-architecture fact, and this handoff only.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T01)
- Approved inputs: Existing frozen P09 v2 catalog/checkpoint artifacts and the root-provided RED receipt.
- Current branch/worktree: Preserve all pre-existing shared worktree changes.

## Completed

- Added public `readRefinementBase(catalogCheckpoint, expectedBasis, scope, budget)` to the existing path-free reader.
- Factored the existing v2 five-payload reopening checks into one private finite helper used by both the legacy view path and the refinement-base path.
- Reopened the pinned first checkpoint and typed joint outcomes, retained the exact selected LOCAL/joint candidate records before legacy admission consolidation, and rejected unexpected producer, v2 receipt, source basis, or scope identities.
- Passed the verified catalog source-map payload descriptor and validated header context to the typed input alongside the exact Step07 catalog checkpoint.

## Current state

- The reader calls the approved six-argument `OntologyRefinementInput.readCanonical` overload supplied by the paired input owner. That paired source change is not edited in this scope.
- No actual store, private-V2 import, model, customer execution, build, or test was run.

## Changed files

- `src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java`
- `docs/modules/evidence-ontology/layered-architecture.md`
- `progress/ontology-refinement-canonical-reader.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Per assignment | Root owns serial compilation and direct T01 verification. |

## Decisions

- The base reader keeps the old `readUse` artifact behavior by sharing its unchanged five-payload validation/reopen path; only the new seam stops before `OntologyCatalogConsolidator.consolidateUses`.
- The catalog source-map handoff contains the verified descriptor identity, schema, SHA, media/file metadata, and validated JSONL header context. Per-outcome source maps remain in their existing input records.
- A selected scope must resolve exactly to the reopened LOCAL/joint task identities; a missing or duplicate selected task fails closed.

## Blockers

- None in this owned seam. The root serial verification must run after the paired input overload is present.

## Exact next action

- Root: compile the integrated source and run `OntologyRefinementCanonicalBaseTest` under the existing serial verification lease.

## Resume checks

- Re-read the root coordination inbox before every edit, verification, and final handoff.
- Do not run tests, builds, actual-store diagnostics, model calls, or customer execution from this task.

## Plan closeout destinations

- Durable decisions: Section 5.1 of `docs/modules/evidence-ontology/layered-architecture.md`.
- Remaining issues: Actual 395 typed import and formal persistence are later/root-owned work.
- Verification and output references: RED receipt at `.workspace/ontology-two-layer-implementation-20261023/verification/t01-canonical-reader-red/results.json`; root-owned direct class `org.sourceanalysis.app.artifact.OntologyRefinementCanonicalBaseTest`.
