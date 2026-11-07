# Progress: ontology-call-dedup-discussion

- Status: COMPLETE
- Agent role: root, documentation and read-only call/reuse audit
- Started: 2026-10-20
- Last updated: 2026-10-20
- Scope: record the user's deferred evidence/memory changes in the existing backlog; verify selected frontend uses, backend entries, shared computation and saved-result reuse. No implementation or business calls.
- Owning plan: current user discussion; existing evidence-ontology use-first plan remains unchanged.
- Approved inputs: existing code, frozen task/material manifests and saved requests/results.
- Current branch/worktree: existing shared dirty checkout; unrelated changes preserved.

## Completed

- Checked Git status and read the relevant backlog, scope manifest and current planner/reuse implementation.
- Confirmed finite LOCAL distribution from the saved scope: 12 list uses, 14 document-save uses, six financial-save uses and two backend-only uses, totaling 34.
- Recorded the two approved but deferred evidence-cleanup and memory groups in the existing backlog, including a future full outgoing-field audit of extractor status/uncertainty text.
- Independently filtered all 2,314 existing task records by registered frontend entry membership and closed real dependencies: 29 entries give 370 tasks (91L/184R/29C/66B); keeping the original five as explicit additions gives 31 entries and 395 tasks (93L/205R/31C/66B). Both add zero dependencies outside the selected task set. The 99 finite task identities all match this manifest.
- Reopened the saved audit JSON and checked counts and dependency closure. No source analyzer, production execution or Provider call was run.

## Current state

- Documentation and offline scope audit complete. Recognition design and runtime selections remain unchanged. Undocumented frontend use is not evidence that an endpoint is unused; the smaller scenarios are explicit bounded scopes, not full repository completion.

## Changed files

- This progress file.
- docs/supplements/evidence-to-ontology-improvement-backlog.md: approved deferral only.
- .workspace/ontology-use-implementation-20261018/call-driven-scope-audit-20261020.json: offline counts, exact selected task identities and limitations.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only saved-manifest inspection | Complete | 34 LOCAL across five backend entry identities; two COMPUTATION tasks are distinct from endpoint count. |
| Full saved task metadata selection and dependency closure | Complete | 2,314 original nodes; frontend-only 370, frontend plus original five 395; no extra dependencies. |
| Reopen generated audit JSON | Passed | Counts and finite 99-task identity match verified; zero model calls. |

## Decisions

- Treat the user's “前两个” as the two approved evidence-cleanup and memory/preparation groups; record them without implementation.
- Preserve separate page purposes, parameter conditions and concrete entity definitions when examining shared backend code.
- No full-run launch, source scanner, model request, code or test change.

## Blockers

- None for documentation and read-only audit.

## Exact next action

- Present the verified scope/reuse findings to the user. A new execution scope or reuse-policy change remains a separate decision; do not implement the deferred cleanup/memory groups.

## Resume checks

- Recheck Git status; read this handoff and the saved finite-scope audit before continuing.

## Plan closeout destinations

- Durable decisions: docs/supplements/evidence-to-ontology-improvement-backlog.md.
- Remaining issues: deduplication/reuse feasibility, not production changes.
- Verification and output references: existing saved finite-scope audit and original raw results.
