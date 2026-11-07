# Progress: Current forward witness inventory

- Status: COMPLETE
- Agent role: Read-only provenance inventory for CurrentEditTarget
- Model: inherited GPT-6 Sol
- Started: 2026-11-01
- Last updated: 2026-11-01
- Scope: Existing v24/baseView metadata, actual v19 endpoint acceptance decisions, v11 small HANDOFF_ORIGINS source map, exact hashes and pointers. No production/test edits, compilation, models or large-tree reopen.
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: Parent follow-up; existing real-gate.json and native-upstream-shapes.json; exact v24/v23/v11 publications.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; unrelated work preserved.

## Completed

- Read task scope, checked Git state and measured the small provenance payloads before reading.
- Located the original v19 APPLY decisions in line 2 of ontology-refinement.jsonl, `/adoptionPlan/decisions/0` and `/1`, including exact native f9 preimage and priorView/o77, priorView/o188 target-definition digests.
- Stream-selected exact v19 target definitions at `/derivedView/effectiveCatalog/objects/13` and `/39`; both match the original expected hashes. The catalog is 5,039,918 bytes; no old whole tree was reopened.
- Located the saved v19 operationFacts/0 and selected public relation; the public relation matches v24 exactly without comparing its sanitized value to the full native preimage.
- Read v11 currentOrigin only from the 301K source-map HANDOFF_ORIGINS row. Checked v24→v23→v19→v11 provenance references, all selected physical hashes, scope/basis equality, v24 inherited APPLY decisions and identity DEFER.
- Saved machine-only witness inventory with module references, complete descriptors, row offsets, node pointers/hashes, actual values and proof boundaries.

## Current state

The saved forward witnesses are available with no missing exact original. The two endpoint decisions plus currentOrigin and full authenticated native determine endpoint/current-ID transforms, but a complete current value additionally uses the saved v19 operation/facet witness and independently closed typed dependencies. Those witnesses can be read selectively without the v11 large tree. No production factory or projection was executed by this task.

## Changed files

- progress/current-forward-witness-inventory.md
- .workspace/ontology-current-record-correction-subplan-implementation-20261101/forward-witness-inventory.json

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short --untracked-files=no | Read | Existing changes preserved |
| ls -lh exact provenance payloads | Passed | v24 map 2K/log 116K, v23 map 999B/log 116K, v11 map 301K |
| Read-only provenance/descriptor/node-hash inventory | Passed | Two APPLY decisions, two matching definitions, operationFacts/0, currentOrigin and scope/basis closed |
| Rehash inspected physical inputs after read | Passed | No mismatches; no input or ledger writes |
| Java/tests/models/large v11 catalog | Not run/read | Outside this read-only task |

## Decisions

- Use actual old decision objects, their accepted target definitions and exact source pointers. Current projected endpoints only provide a comparison value after provenance is found.
- v11 origins come from its small source-map row, never its 76MB catalog tree.
- Distinguish material availability from an executed production projection proof.
- MemberEvidence authority labels are not mappings. Old v19 decision objects supply the mapping targets; v24 dispositions only confirm inheritance.
- Current-ID hashing of an unresolved reference does not prove dependency closure. Root must check all initial typed references using its already authenticated native material.
- A public record and full private native record use distinct sanitizer/projection boundaries; quote/sourceReview omissions do not establish a changed definition.

## Blockers

- No exact witness material is missing. Root remains responsible for production authentication, typed dependency closure and scoped projection at the CurrentEditTarget boundary.

## Exact next action

Root may use the exact inventory pointers/descriptors for a bounded CurrentEditTarget factory; no inverse construction from v24 or new semantic/adoption authority is permitted.

## Resume checks

Read this file, Git state and exact saved provenance references before continuing.

## Plan closeout destinations

- Durable decisions: parent-owned business-view-derivation.md
- Remaining issues: parent owning plan/backlog
- Verification and output references: .workspace/ontology-current-record-correction-subplan-implementation-20261101/forward-witness-inventory.json

Keep this handoff while the owning plan remains active.
