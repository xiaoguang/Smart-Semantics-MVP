# Progress: ontology-refinement-raw-union

- Status: COMPLETE
- Agent role: Terra/xhigh production implementation
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: v3 refinement raw-artifact preservation and finite exact union only
- Owning plan: docs/plans/evidence-ontology-two-layer-implementation.md
- Approved inputs: frozen v2 refinement input; owning runtime effective catalog; T07 Storage4 RED receipt
- Current branch/worktree: shared source-code worktree (dirty; preserve unrelated changes)

## Completed

- Read source-scoped instructions, the T07 task brief, root coordination inbox, and the Storage4 RED receipt.
- Confirmed the focused regression covers additional runtime raw preservation and inherited-byte replacement rejection.
- Replaced the v3 raw-array equality gate with finite exact-union validation in `OntologyCatalogPublisher`.
- Recorded the v3 program-owned raw root, exact union, raw-free catalog, single log snapshot, and fresh-reader ordering contract.

## Current state

`OntologyCatalogPublisher.publishRefined` now preserves every inherited `(taskRef, diagnostic, rawBytes)` entry exactly, accepts additional effective identities, rejects duplicate/colliding identities and altered inherited bytes, and retains supplied effective order. It does not mutate either supplied raw array or create a raw artifact.

## Changed files

- `progress/ontology-refinement-raw-union.md` — this task handoff.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java` — v3 finite raw-union guard.
- `docs/modules/evidence-ontology/source-first-response-contract.md` — v3 raw storage and reader contract.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Supplied T07 Storage4 RED receipt | RED confirmed | 3 passed, 1 failed: additional raw artifact rejected |
| Static implementation inspection | PASS | Effective raw array is validated in place, then logged once and removed from catalog; existing reader restores log order |
| T07 Storage4 focused test | Not run (root lease) | Root must rerun supplied four-test class; this implementation lane must not run builds/tests |

## Decisions

- No LLM/product-content generation, network, customer execution, or business-model changes.
- Do not alter `OntologyArtifactReader`; it already validates the persisted raw count and hashes.
- Keep v1/v2 producer paths unchanged.
- Preserve effective raw order by validating in place rather than rebuilding/sorting the array.

## Blockers

- None.

## Exact next action

Root: run the leased T07 Storage4 focused test / verification; this implementation lane must not run builds or tests.

## Resume checks

- Re-read the root inbox before every edit, verification, and final handoff.
- Inspect the focused test and working-tree ownership before continuing.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-response-contract.md`
- Remaining issues: root T07 coordination handoff
- Verification and output references: `.workspace/ontology-two-layer-implementation-20261023/verification/t07-raw-union-red/results.json`
