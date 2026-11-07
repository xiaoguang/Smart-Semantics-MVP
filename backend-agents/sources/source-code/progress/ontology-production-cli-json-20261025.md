# Progress: Finite command-result JSON for staged CLI

- Status: COMPLETE for bounded unit 8; full ontology stage/readiness remains separate
- Agent role: bounded production CLI owner under root coordination
- Model: Luna/xhigh/fast tests, Terra/xhigh/fast implementation, Sol/xhigh/fast review
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: explicit JSON summaries for real configured operations; default text/raw behavior and no-config discovery retained
- Owning plan: `docs/plans/evidence-ontology-production-remediation-implementation.md`, unit 8
- Approved inputs: `W/briefs/cli-json-summary-finite-handoff.md`; no customer raw or business-model calls
- Current branch/worktree: shared module checkout; no branch/worktree operation

## Completed

- Read the actual unique CLI dispatcher, ontology and technical parsers, `RunInspection`, ontology/technical output DTOs, artifact query keys, and existing capabilities. The finite seam and truthful field rules are recorded in `docs/modules/source-analysis-stage-orchestration.md`.
- Luna/xhigh/fast added direct configured-CLI JSON and capability assertions only in `OntologyScopedSelectionFreezeTest`, `OntologyUseConfiguredRuntimeTest`, and `SourceAnalysisCliCapabilitiesTest`; root ran the exact selectors before production implementation.
- After a test-only AssertJ API correction, root's `W/verification/cli-json-ontology-six-corrected-red` compiled tests and observed three true JSON command failures plus two capability misses; seven parameterized invocations passed. Terra added ontology parser/output JSON and truthful capabilities through three bounded CLI package classes. An internal saved-v12 preflight constructor missed the new boolean and failed main compilation once; Terra appended the accurate `false` without changing the guards. Root's `W/verification/cli-json-ontology-ctor-corrected-twelve-green` explicitly compiled all three main classes and passed all 12 parameterized invocations, with no skips or source drift. Sol/xhigh/fast finite review `W/development/cli-json-ontology-sol-review-01/final.txt` reported no Critical or Important finding. Business calls remained zero.
- Luna/xhigh/fast added technical explicit JSON assertions to three existing `TechnicalAnalysisSourceAdmissionTest` methods. Root's `W/verification/cli-json-technical-three-red` compiled that test and saw all three fail at the real `--format json` parser with controlled exit2. Terra added the separate technical JSON parser/projection and truthful capabilities in the same three bounded CLI classes; the first targeted run passed blocked R1 and fresh inspect, while R3 reached a test expectation that incorrectly omitted retained upstream output groups. Luna changed only that expectation to exact saved `TechnicalRunOutput.availableOutputs()`; the three v2 entry-evidence query keys remained exact. Static review found the new execute summary unnecessarily reopened already produced R1/R2/R3 publications; Terra changed execute to use its existing saved output and persisted-equal request, leaving the fresh inspect lineage gate intact. Root's `W/verification/cli-json-technical-saved-output-three-green` explicitly recompiled the three main classes and passed all three technical selectors without skips or source drift. Business calls remained zero.

## Current state

- Ontology start/execute/inspect now accept explicit JSON and preserve default two-line text. Queued/failed unknowns are null, scoped LOCAL has no false artifact key, and C exposes four real raw keys. Capabilities now lists callable LOCAL/C and actual entry-evidence query forms; R/B remain unavailable.
- Technical collect/analyze/assemble now also accept explicit command-result-v1 JSON; default five-field envelopes stay on the original branch, and technical inspect remains text by default. Explicit technical inspect first reopens the saved source/lineage/publications; execute uses the saved result and persisted-equal typed request, checking only the small blocked-R1 readiness module for its queryable key. Entry-evidence-v2 lists exactly three physical query keys, while available output groups include the real retained upstream groups. A saved legacy ontology catalog/refinement request cannot distinguish these two original targets, so the finite summary labels both `ONTOLOGY_CATALOG` without guessing. Sol/xhigh/fast technical review `W/development/cli-json-technical-sol-finite-review-01/final.txt` found no Critical or Important issue. Its stated untested v2 JSON boundary is narrower than written: the third direct selector covers **saved v2 inspect JSON**, while v2 execution JSON and duplicate format combinations are not separate tests. These are not asserted as broader coverage.

## Changed files

- `docs/modules/source-analysis-stage-orchestration.md`: accurate finite result seam and existing capability boundary.
- The three named ontology direct test files above plus three methods in `TechnicalAnalysisSourceAdmissionTest`; original answers at `W/development/cli-json-ontology-luna-tests-01/final.txt` and `W/development/cli-json-technical-luna-tests-01/final.txt`, and the latter test correction at `W/development/cli-json-technical-luna-groups-correction-01/final.txt`.
- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java`, `TechnicalAnalysisConfiguredRuntime.java`, `SourceAnalysisCliCapabilities.java`, and new finite `SourceAnalysisCliCommandResult.java`; before copies in `W/before/cli-json-ontology-wave-1`, `W/before/cli-json-ontology-ctor-fix`, `W/before/cli-json-technical-wave-1`, and `W/before/cli-json-technical-execute-reopen-fix`.
- This progress record.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only parser/DTO/source review | COMPLETE | No compilation, tests, source analysis, or business calls in this design step. |
| Luna direct test authoring and root RED | BEHAVIOR RED | `W/verification/cli-json-ontology-six-corrected-red`: test compilation0, 5 failures/7 passes across parameterized invocations. |
| Root ontology command-result verification | 12/12 PASS | `W/verification/cli-json-ontology-ctor-corrected-twelve-green`, three explicit main classes, no skips/source drift. |
| Sol finite ontology review | CLEAN | `W/development/cli-json-ontology-sol-review-01/final.txt`, no Critical/Important. |
| Root technical parser behavior RED | 3/3 expected FAIL | `W/verification/cli-json-technical-three-red`, test compile0, each explicit JSON rejected at real parser. |
| Root technical command-result verification | 3/3 PASS | `W/verification/cli-json-technical-saved-output-three-green`, three explicit main classes, no skips/source drift. |
| Root shared formatter/capability/capacity controls | 14/14 PASS | `W/verification/cli-json-shared-ontology-and-capacity-fourteen-controls`, eight directly related selectors, test compile0, no skips/source drift. |
| Sol finite technical review | CLEAN | `W/development/cli-json-technical-sol-finite-review-01/final.txt`, no Critical/Important, no source edits. |

## Decisions

- Use actual saved run/request/output references; no second graph preparation or frozen-manifest reopen for a summary.
- Explicit JSON only for operation parsers that implement it. Preserve default outputs and exact artifact bytes.
- Unknown counts/admission remain null; the legacy background `requiredScopeComplete` is distinct from this stage's execution and the 395 logical selection.

## Boundaries

- Unit 8 exposes machine-readable summaries of real saved runs, not physical throughput or whole-scope business completion. R/B execution, universal v12 stage consumers, and core99/full395 cache reuse belong to the still-open stage unit. Business-model calls for this unit remained zero.

## Exact next action

- No more unit-8 source or test edits are required. Hand the finite accepted contract and receipts to root for the overall plan ledger, then move to the separately assigned scoped R/B stage design before new implementation.

## Resume checks

- Re-read current ontology/technical runtime before patching because the shared checkout has concurrent scoped and technical work.
- Coordinate exact production source list and target selectors with root; only root runs heavy checks.

## Plan closeout destinations

- Durable decisions: `docs/modules/source-analysis-stage-orchestration.md`
- Remaining issues: R/B, task-level status, technical runtime JSON branch
- Verification and output references: this record until targeted RED/GREEN and review receipts are added
