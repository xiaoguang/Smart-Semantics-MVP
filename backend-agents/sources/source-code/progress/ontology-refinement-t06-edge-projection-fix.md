# Progress: ontology refinement T06 edge projection fix

- Status: COMPLETE
- Agent role: Terra / xhigh production thinfix
- Model: gpt-6.1-sol / xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyReadingProjection.java`, `OntologyCatalogRenderer.java`, this progress handoff, and only directly applicable design facts if the scoped renderer correction requires them
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T06)
- Approved inputs: Existing frozen test fixtures and the root-provided T06 RED receipt; no model, network, customer execution, or generative content is planned
- Current branch/worktree: Shared dirty worktree; all unrelated changes are preserved

## Completed

- Read the source-agent instructions, the approved T06 plan boundaries, the root coordination inbox, current projection/renderer production code, and the direct actual-projection test.
- Confirmed the new RED requires actual relation directions to remain intact while explicit detail-line parents provide only visible graph endpoints.
- Replaced the one-sided detail-row graph projection with independent endpoint projection. A relation remains one relation row and retains its original `from`/`to`, `lineRef`, and any `relatedSource`; only the lightweight graph endpoints can become explicit parent documents.
- Corrected the renderer's empty scope option so it clears scope rather than selecting scope index zero, and updated the assigned T06 current-fact document.

## Current state

- The implementation and its directly covering checks are complete. No tests, fixtures, public contracts, model calls, or customer execution were changed.

## Changed files

- `progress/ontology-refinement-t06-edge-projection-fix.md` — this handoff.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReadingProjection.java` — explicit parent projection on either actual detail-line endpoint.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java` — empty scope option resets to all projected records.
- `docs/modules/evidence-ontology/candidate-graph-view.md` — current T06 projection and scope behavior.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root-inbox read before this edit | passed | `No updates yet.` |
| T06 RED receipt inspection | passed | The direct actual-projection contract includes `l3`, `l12`, `l271`, `l170`, and `l186`. |
| Authorized direct verification | passed | `t06-edge-projection-fix-green-20261023`: main/test compilation passed; 15 tests across the four named classes passed. |

## Decisions

- No parent, visible endpoint, business identifier, or name will be inferred. Only `ParentIndex` registrations created from explicit `DOCUMENT` / `DETAIL_LINE` records may replace a hidden line endpoint.
- Projected relation records will remain deep copies of their actual rows; graph endpoints are a lightweight reading projection only.

## Blockers

- None.

## Exact next action

- Root may integrate this scoped green handoff; do not run broader verification from this task.

## Resume checks

- Read the root coordination inbox before every edit, verification boundary, and final handoff.
- Preserve unrelated dirty-worktree changes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/candidate-graph-view.md` now records endpoint-by-endpoint explicit-parent projection and the scope-reset behavior.
- Remaining issues: root-owned integration and all unrelated T06 work.
- Verification and output references: `.workspace/ontology-two-layer-implementation-20261023/verification/t06-edge-projection-fix-green-20261023/results.json`.
