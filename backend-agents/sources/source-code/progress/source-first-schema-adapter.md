# Progress: source-first schema adapter

- Status: COMPLETE
- Agent role: private schema adapter for E116 Luna probe
- Model: GPT-6 Sol
- Started: 2026-10-16
- Last updated: 2026-10-16
- Scope: experimental v1-to-v2 response Schema adaptation only, no production edits or business model calls
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md
- Approved inputs: frozen v1 Schema, source-first input and response contracts, E116 reading packet
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; preserve existing changes

## Completed

Read scope guidance and target response/input contracts; checked Git status.

## Current state

Adapter and final packet-bound v2 Schema are complete. Primary agent is reviewing the reading packet and owns the model call.

## Changed files

This progress file, `.workspace/source-first-luna-probe-20261016/schema_adapter.py`, and `.workspace/source-first-luna-probe-20261016/response-schema.json`.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | done | Existing unrelated changes preserved. |
| `python3 -m py_compile …/schema_adapter.py` | passed | Adapter syntax valid. |
| Dry adaptation and local AJV 6 compile | passed | Complete v1 Schema adapted; AJV 6 compiled a draft-07-compatible copy. The emitted Schema remains draft 2020-12. |
| Actual packet adaptation and local AJV 6 compile | passed | 339 material refs, 489 use refs, 489 execution contexts; 215 local refs resolve; zero `$ref` siblings; ten ontology categories retained. |

## Decisions

Adapt the complete old Schema mechanically and retain all ten ontology categories and typed business contracts. The six `$ref` sibling descriptions are removed without altering references. Material/use/context enums come from the actual packet. Output file is 77,784 B formatted; compact JSON would be 37,270 B. No production schema or parser was changed.

## Blockers

None in the offline adapter. AJV 6 required a draft-07-compatible in-memory copy (`$defs` renamed to `definitions`) to compile; actual Codex service acceptance remains for the primary agent's model call.

## Exact next action

Primary agent can use `response-schema.json` in the E116 probe and verify service acceptance and the actual response.

## Resume checks

Read this progress and inspect the private generated Schema before any new probe call.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-first-response-contract.md
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Verification and output references: docs/modules/evidence-ontology/source-first-probe-20261016.md
