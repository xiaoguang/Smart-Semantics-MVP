# Progress: JDT context-pruning research

- Status: COMPLETE
- Agent role: JDT research subagent
- Model: GPT-6
- Started: 2026-10-16
- Last updated: 2026-10-16
- Scope: Read-only analysis of existing JDT source/index and official JDT APIs; bounded E116 saved-request/source-map check; one Chinese research note.
- Owning plan: Evidence-to-ontology context-pruning investigation requested by parent agent.
- Approved inputs: Existing repository source, saved artifacts, and official primary documentation only.
- Current branch/worktree: nested `linguan-prototype-v2` repository on `codex/technical-analysis-cli-vue-deps`; preserve all existing changes.

## Completed

- Read root, prototype, backend-agent, and source-code AGENTS rules; checked Git status before writes.
- Inspected JDT helper/protocol, index reader, entry context, navigation resolver, ontology projector, and official Eclipse/MyBatis APIs.
- Wrote the Chinese JDT findings note with primary links and concrete saved-output limits.
- Joined E116 attempt2 `input.bodies`/`declarations` through materialRef to `sourceMap.materialOrigins`; measured project Spring/MyBatis usage and zero submitted third-party framework implementation bodies.

## Current state

- Findings file includes the requested E116 framework follow-up. Current projector already deduplicates exact bodies; the 53,955 bytes in 17 transaction-annotated project methods are not a removable-byte estimate.

## Changed files

- `progress/jdt-pruning-research.md`
- `docs/modules/evidence-ontology/research/jdt-pruning-20261016.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Completed | Workspace already contains unrelated modified and untracked files. |
| Official Eclipse JDT API and MyBatis Generator docs | Read | Constructor/body/binding/statement APIs and generated Criteria behavior confirmed. |
| `git -C linguan-prototype-v2 status --short -- <owned files>` | Completed | Only the two owned files are new under this task; nested repository has many unrelated changes. |
| Attempt2 E116 JSON/sourceMap read-only join | Completed | 303 bodies, 294 declarations, 339 project-origin materials; 0 third-party framework implementation body/declaration. |

## Decisions

- Do not run JDT, Maven, tests, capture, model calls, or customer source reanalysis.
- Count source origin and submitted bytes separately from business relevance; project annotations, generated Example declarations, and Mapper XML are not automatically removable.

## Blockers

- None.

## Exact next action

- Parent agent integrates the E116 zero-framework-implementation result and the project-usage boundary into the user response.

## Resume checks

- Recheck Git status and existing research note before continuing.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/research/jdt-pruning-20261016.md`
- Remaining issues: Owning design/backlog if later adopted.
- Verification and output references: Research note and this progress file.
