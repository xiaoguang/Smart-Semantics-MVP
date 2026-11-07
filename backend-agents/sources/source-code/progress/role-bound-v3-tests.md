# Progress: role-bound v3 contract tests

- Status: COMPLETE
- Agent role: private experiment RED contract tests
- Model: GPT-5 / test-writing role
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: `.workspace/frontend-use-role-bound-v3-20261018/test_role_bound.py` and this handoff only
- Owning plan: `docs/modules/evidence-ontology/frontend-use-role-bound-v3-experiment-20261018.md`
- Approved inputs: old v1 neutral corpus and frozen U6/U8/U9 response bytes; no provider or business-model call
- Current branch/worktree: existing checkout; unrelated worktree changes preserved

## Completed

- Read the nearest repository, backend-agent and source-code instructions.
- Read the active v3 experiment design, prompt, existing v3 progress template and old v1/v2 direct tests.
- Created the private v3 contract test and recorded the targeted RED phases.
- Root implementation completed the private adapter and batch preflight; the final root-transcribed receipt reports all 14 direct tests passing.

## Current state

The private v3 test contract is complete and frozen with the experiment. It
covers fixed endpoint maps, role-bound quantities, dependency quarantine,
deterministic derived formulas, strict source closure, reopen/replay, and
batch preflight. No production Java, legacy v1/v2 artifact, or business model
fixture was changed by this subtask.

## Changed files

- `.workspace/frontend-use-role-bound-v3-20261018/test_role_bound.py`
- `progress/role-bound-v3-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `python3 .workspace/frontend-use-role-bound-v3-20261018/test_role_bound.py` | GREEN (root-transcribed receipt) | 14 tests passed in 17.436s; exit code 0; test SHA256 `337ce54e41d4f68d6f954d612064df38b789eac0cc0df26dbd4077489c3fddf`. Receipt nature is explicitly a transcription, not a raw process log. |

Observed RED-to-GREEN progression:

- Initial adapter/API contract: 10 tests failed at the intentional missing-adapter assertion; after adding the multiple-CURRENT preflight, the same missing-adapter RED was 11 tests. Root implementation brought this group GREEN.
- Dependency and calculation contract: the persistence-only frontend evidence case produced two metrics (12-test run, one failure); the added `sourceFilters` and ratio-boundary requirements exposed interim Schema/derivation failures. Root implementation brought the focused dependency and formula checks GREEN.
- Real source and execution lifecycle: J48 returned B303-B308 instead of the computed B306 closure (13-test run, one failure), and the standalone batch test then failed at missing `preflight_tasks`. Root implementation brought source closure and all-task preflight GREEN in the final 14-test receipt.

The final test list is: legacy V1/V2 and U6/U8/U9 fixture preservation; J4 prior-byte/request preservation; J48 fact/navigation/source closure; multiple-CURRENT rejection; fixed schema maps; valid same-kind formula derivation; single-operation exclusion; amount/count rejection; entity/comparison dependency quarantine; strict invalid-quote dependency failure; third-endpoint Schema rejection; frontend-only persistence rejection; exact reopen/replay; and all-task batch preflight before dispatch.

## Decisions

- Keep old U6/U8/U9 responses as bytes-only offline priors; do not put their semantic conclusions into request builders.
- Keep v1/v2 exports visible as legacy modules and leave their artifacts untouched.
- Require a seven-block connection shape and fixed root object maps; do not add a parallel schema or business fixture.
- Use each comparison pair's observed SOURCE refs for selection evidence and the neutral backend body for persistence evidence. Third-endpoint detail is Schema-invalid with `derived=None`.
- Quantity roles include a separate `sourceFilters` array; conditions remain execution conditions. Ratio candidates require boundaries as well as evidence and comparability.

## Blockers

- None within this subtask. The final receipt records the 14-test GREEN result. Root separately reports that all nine frozen request replays passed; that replay result is not independently re-run here.

## Exact next action

No further test or adapter changes. Preserve this handoff for plan closeout.

## Resume checks

Read this file and the root-transcribed GREEN receipt before any future
continuation; do not rerun model or batch work from this test handoff.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/frontend-use-role-bound-v3-experiment-20261018.md`
- Remaining issues: v3 implementation and semantic review owned by the parent agent
- Verification and output references: this progress file and the new direct test file
