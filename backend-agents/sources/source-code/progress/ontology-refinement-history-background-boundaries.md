# Progress: ontology-refinement-history-background-boundaries

- Status: IN_PROGRESS
- Agent role: Terra/xhigh production boundary repair
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyRefinementHistory`, `OntologyReadingProjection`,
  `OntologyCatalogRenderer`, this progress record, and the applicable current-fact
  documents only.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md`
- Approved inputs: Frozen v7 correction lineage, the frozen history manifests,
  current direct-test fixtures, and the root-issued boundary instructions. No
  generative-model input or output is planned.
- Current branch/worktree: Existing shared dirty worktree; unrelated changes are preserved.

## Completed

- Read the source-agent rules, relevant plan/module documents, direct-test RED
  receipts, and the root coordination inbox.
- Confirmed the three bounded changes: five-stage finite history replay, blank
  `existingRef` preservation, and explicit background display separation.
- Recorded the accepted current facts before implementation, including the
  finite history bound, private historical metadata boundary, and the background
  reference disclosure.
- Implemented the frozen history changes before projection/renderer work:
  max five stages (two relation, three facet), blank-ref lookup skip, final
  metadata allowlist, and stage/key-indexed range witness receipts.
- Implemented explicit `mechanismBackground: true` graph/list separation while
  retaining full trace records and finite background detail access.

## Current state

- The direct source slice is GREEN. Root-owned frozen five-stage replay, reopen,
  and browser checks remain separate and were deliberately not started here.

## Changed files

- `progress/ontology-refinement-history-background-boundaries.md` — active handoff.
- `docs/modules/evidence-ontology/corrections.md` — finite replay and retained
  historical metadata facts.
- `docs/modules/evidence-ontology/candidate-graph-view.md` — explicit background
  display and browser-boundary facts.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementHistory.java`
  — finite fifth-stage support, blank ref preservation, and retained frozen
  metadata/witness receipts.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReadingProjection.java`
  — explicit background node/edge exclusion only.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java`
  — business-list filtering, collapsed background reference area, and safe
  historical-message aliases.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Existing T06 background RED | CONFIRMED | 5 tests: 4 pass, 1 expected graph-node failure for `o382`. |
| `serial_verify.py` + `run_refinement_checks.py` | PASS | Main compile 0; test compile 0; 22/22 direct tests passed. Receipt: `verification/t04-t06-final-boundaries-green/results.json`. |

## Decisions

- Product-content generation inventory: none. No model, network, customer
  execution, public-contract, or external side effect is in scope.
- History remains a finite, historical-only adapter: at least one `RELATION` and
  one `FACET`, no more than two relation stages and three facet stages.
- Only a literal boolean `mechanismBackground: true` controls the display
  boundary. No name, table, path, or semantic inference is added.

## Blockers

- None. Root owns the fifth-stage actual replay, reopen, and browser checks.

## Exact next action

- Hand off the GREEN direct receipt and named changed paths; do not wait for or
  start the root-owned actual replay, reopen, or browser work.

## Resume checks

- Read the root coordination inbox before every edit, verification, and final handoff.
- Preserve all unrelated dirty-worktree changes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/corrections.md` and
  `docs/modules/evidence-ontology/candidate-graph-view.md`.
- Remaining issues: root-owned frozen actual replay/reopen/browser receipts.
- Verification and output references: root's successor verification directory.
