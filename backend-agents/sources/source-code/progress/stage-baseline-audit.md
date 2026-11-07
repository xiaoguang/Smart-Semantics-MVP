# Progress: stage-baseline-audit

- Status: COMPLETE
- Agent role: Independent read-only baseline replay audit
- Model: Inherited audit task agent
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Verify all recorded baseline hashes and replay only saved E116/E114 validation with the original owned_adapter.py; inspect source retention and reusable entity-reference parsing.
- Owning plan: docs/modules/evidence-ontology/scene-bound-ontology-experiment-20261017.md; parent task's approved E116 two-stage thin implementation and scene-bound-stage-contract-20261017.md.
- Approved inputs: docs/modules/evidence-ontology/source-owned-facts-baseline-20261017.json and its existing frozen local workspace references.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps, shared /Users/yexiaoguang/Documents/ErpMock; pre-existing unrelated modifications preserved.

## Completed

- Read root, prototype, backend and source-scoped AGENTS.md and progress/TEMPLATE.md.
- Read baseline contract and inspected manifest inventory without printing large source JSON.
- Verified all 46 recorded hash references; no mismatches.
- Serially replayed original E116/E114 raw answers through the original adapter with saved packet and Schema; exact diagnostic equality against validation.json and saved-record validation.
- Verified all original fields and complete body text remain equal to the frozen distinction-flow upstream for both packets; all sourceFacts resolve to nonempty saved bodies.
- Inspected 29 E116 and 7 E114 critical source addresses: all retained FULL_TEXT and identical to their frozen upstream body.
- Confirmed 79 protected old files unchanged after replay.
- Located existing entity-reference resolver closures and recorded safe thin-reuse boundary.

## Current state

- Audit result PASS means baseline integrity and reproducibility only. E116 remains invalid with 31 errors; E114 remains invalid with 13 errors; both projections are null.
- Generative model calls, source capture, customer builds, adapter/design modifications and test suites: zero.
- Machine-readable result is saved at .workspace/scene-bound-ontology-20261017/baseline-replay-audit.json.

## Changed files

- progress/stage-baseline-audit.md
- .workspace/scene-bound-ontology-20261017/baseline-replay-audit.json (new audit output only)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | Read | Existing root/frontend changes and untracked prototype retained. |
| Inline python3 -B manifest hash audit | PASS | 46/46 recorded references match; 0.073 seconds. |
| Original owned_adapter.validate E116 | Reproduced invalid answer exactly | 31 errors; saved validation and saved record equal; 4.109 seconds. |
| Original owned_adapter.validate E114 | Reproduced invalid answer exactly | 13 errors; saved validation and saved record equal; 2.231 seconds. |
| Read saved audit and original parser source | PASS | Exact raw/packet/Schema fingerprints and request copies; existing resolver remains private closure. |

Combined hash/import/two-replay audit elapsed 6.910 seconds. No old save_reopen writer was invoked.

## Decisions

- Treat saved invalid answers as immutable evidence; compare diagnostics exactly without repairing them.
- Restrict executable checks to manifest hashes and two saved validations.
- Existing adapter_v5.py:846/858/872 reference resolution can be thinly extracted or equivalently reused; it is not a standalone public entity parser today. Do not synthesize omitted categories to force the old complete-response validator to pass a new stage.
- SOURCE_LINK and GLOBAL already share endpoint resolution. Existing source text retention does not imply recovered methods have controls/exits or SQL analysis trees.
- E114's missing backend progress/new-save material remains absent; never import E116 conclusions into it.

## Blockers

- None.

## Exact next action

- Parent may use this audit as the unchanged-baseline gate for the approved thin stage implementation. This subtask requires no further execution.

## Resume checks

- Re-read this file and audit JSON; preserve old adapter/workspace, raw answers and validation records. Run no additional model or broad test job under this audit task.

## Plan closeout destinations

- Durable decisions: Parent-owned scene-bound experiment documentation.
- Remaining issues: Parent-owned experiment findings/backlog.
- Verification and output references: .workspace/scene-bound-ontology-20261017/baseline-replay-audit.json

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
