# Progress: Cross-group publication and graph

- Status: COMPLETE
- Agent role: Thin publication, reference rewriting and graph export
- Model: inherited Codex session
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: New experiment publisher, its direct tests, publication contract and new graph only
- Owning plan: docs/modules/evidence-ontology/canonical-cross-group-experiment-design.md
- Approved inputs: Read-only ontology-canonical-consolidation-experiment-20261021/run-1; accepted decisions provided by parent task
- Current branch/worktree: existing shared working tree; root git status checked; unrelated changes preserved

## Completed

- Read applicable instructions, experiment design and real graph builder interface.
- Inspected real canonical and record mapping structures and concept reference paths.

## Current state

- Publisher and thin graph adaptation implemented; no model or external source generation used.
- Registry covers owners, possible-duplicate definitionIds, pending/export definitionId, record targetIds and targets.id. rawOwnerKeys are preserved origin keys, not active references. Facts have no observed concept-ID fields.
- Old graph builder exports buildGraph(catalogPath, outputDir, {vendorDir, simulated}); reuse read-only builder and local graph-v4/vendor.

## Changed files

- progress/cross-group-publication.md
- .workspace/ontology-cross-group-consolidation-experiment-20261021/run-1/cross-group-publish.mjs
- .workspace/ontology-cross-group-consolidation-experiment-20261021/run-1/cross-group-publish.test.mjs
- .workspace/ontology-cross-group-consolidation-experiment-20261021/run-1/publication.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | complete | existing unrelated root and frontend changes preserved |
| Read-only Node JSON structure inspection | complete | 777 definitions, 11824 records; 1330 owners; 2913 targetIds and 2913 targets.id |

| node --test cross-group-publish.test.mjs | passed 6/6 | real P1/P2 engineering fixtures; 774 definitions, 53 objects, 365 drawable relations, 3 quarantine |
| Node VM copied graph app execution | passed | 3 source facets, original definitions, save conditions and delete_flag filter visible in detail markup |
| Browser file: URL visual check | blocked by browser policy | No workaround attempted; user may open standalone HTML directly |

## Decisions

- Source facets preserve every original definition, fact, scope, member and source address. The chosen representative supplies identity and label only.
- Accepted SAME overlap is checked as a complete component; a DIFFERENT contradiction rejects that component while preserving independent groups.
- Only direct experiment tests may run; no Maven, customer build or full suite.

## Blockers

- Real browser visual verification remains unavailable because the browser tool rejects file: URLs. Offline graph projection, app syntax and real detail rendering have direct tests.

## Exact next action

- Parent can publish accepted decisions through the documented CLI to each new output directory; preserve this handoff until owning plan closeout.

## Resume checks

- Read this file and git status; verify old input hashes and owned new file names.

## Plan closeout destinations

- Durable decisions: new experiment publication.md and owning experiment design maintained by parent.
- Remaining issues: publication.md limitations and parent handoff.
- Verification and output references: this progress and parent delivery record.

Keep this handoff while the plan is active.
