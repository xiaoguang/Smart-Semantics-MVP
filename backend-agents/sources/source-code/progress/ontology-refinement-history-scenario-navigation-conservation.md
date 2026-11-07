# Progress: ontology refinement history scenario navigation conservation

- Status: COMPLETE
- Agent role: Terra/xhigh production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyRefinementHistory.java` and this handoff only. No test, renderer, runtime, schema, public-contract, model, or source-execution changes.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md`, finite historical replay and its T06 reading projection boundary.
- Approved inputs: the hash-verified final catalog already opened by `OntologyRefinementHistory`, the current replay working catalog, and the root-owned scenario-navigation RED receipt.
- Current branch/worktree: shared dirty worktree; unrelated changes are preserved.

## Completed

- Read the root coordination inbox, the existing history projection, the final section of the approved two-layer plan, the frozen scenario-navigation RED receipt, and the existing browser scope contract.
- Confirmed the pre-change projection contains only `working.scopes`; the frozen receipt records six source scenario keys missing from formal navigation, without a business-fact change.
- Updated `OntologyRefinementHistory` so the already SHA-verified final catalog is supplied to scope projection. When its `explanationLayer.scenarios` array is present, full source records are retained once at `metadata.historyPresentationScenarios`; only exact current object/relation references produce the four-field navigation view, before the unchanged working scopes. Unprojectable entries retain their source record and receive `HISTORY_PRESENTATION_SCENARIO_UNRESOLVED`.

## Current state

- The approved narrow code change is complete and ready for the assigned direct History verification. No source catalog, HTML, renderer, schema, business collection, or model-facing data was changed.

## Changed files

- `progress/ontology-refinement-history-scenario-navigation-conservation.md` — current task handoff.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementHistory.java` — source-scenario navigation conservation.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `verification/scenario-navigation-conservation-red.json` | Existing RED | All six frozen source scenario keys are absent from formal navigation; `businessFactsChanged` is false. |
| `serial_verify.py run_refinement_checks.py final-history-scenario-green org.sourceanalysis.app.analysis.knowledge.OntologyRefinementHistoryTest analysis/knowledge/OntologyRefinementHistory.java` | GREEN | Current main compilation and test compilation passed; 5 tests passed, 0 failures, 0 container failures. Receipt: `verification/final-history-scenario-green/results.json`. |

## Decisions

- This is presentation/navigation conservation only: it must not affect semantic replay comparisons, source review, adoption, relationship proof, raw artifacts, prompts, schemas, or public versions.
- The existing renderer consumes exactly `key`, `name`, `objectRefs`, and `recordKeys`; it is outside this task.

## Blockers

- None.

## Exact next action

- Root may run its separately owned selected-395 replay and browser navigation proof. This worker must not rerun the 54 MB history driver.

## Resume checks

- Read `.workspace/ontology-two-layer-implementation-20261023/development/final-scenario-navigation-conservation/root-inbox.md` before every edit, verification boundary, and final handoff.
- Preserve unrelated dirty-worktree changes.

## Plan closeout destinations

- Durable decisions: approved two-layer plan and root delivery receipt.
- Remaining issues: root-owned actual selected-395 replay and browser interaction proof.
- Verification and output references: `verification/scenario-navigation-conservation-red.json` and `verification/final-history-scenario-green/results.json`.
