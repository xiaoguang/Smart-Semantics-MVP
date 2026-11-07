# Progress: source-first response contract design

- Status: COMPLETE
- Agent role: response-contract design subagent
- Model: GPT-6
- Started: 2026-10-16
- Last updated: 2026-10-16
- Scope: read current ontology response/schema/validation consumers; write only this progress file and `docs/modules/evidence-ontology/source-first-response-contract.md`
- Owning plan: `docs/plans/evidence-ontology-source-first-remediation.md`
- Approved inputs: current source-code module implementation and saved design/acceptance documents; no customer scanner, build, test, model or Provider call
- Current branch/worktree: shared `linguan-prototype-v2` checkout; extensive pre-existing modifications preserved

## Completed

- Read repository/source-scoped instructions and current `OntologyRequestFactory`, `OntologyWireContract`, `OntologyResultValidator`, `OntologyResponse`, reference index and value-navigation contracts.
- Agreed field direction with parent: model cites exact evidence selections and facts; program resolves source positions; ten ontology classes and full pair priors remain.
- Wrote `source-first-response-contract.md` with the v1→v2 field migration, typed ordering assertions, validation/consumer changes, version boundary, and a partial JSON shape example.
- Clarified that an evidence-backed unconditional straight sequence may have `guardConditionRef: null`; guarded branches/configuration/loops need their actual condition, and unsupported order is `UNKNOWN` or omitted. A formal measure claiming `COMPLETE_WITHIN_PROVIDED_SCOPE` requires an exit fact; `PARTIAL` can omit it only with a stated static gap.

## Current state

- Design delivered for integration into the owning plan. This is design only; present code remains v1.

## Changed files

- `progress/source-first-response-design.md` (this task).
- `docs/modules/evidence-ontology/source-first-response-contract.md` (target design).

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` before edits | inspected | Shared checkout already has many changes; no unrelated files touched. |
| Bounded reads of source contracts | inspected | Located model-authored location IDs in evidence, candidates, stages, measures and location reviews. |
| Local Markdown link check | passed | Both relative links resolve. |
| JSON example parse | passed | One fenced JSON example parses. It is intentionally only a partial response shape. |
| `git status --short --` for owned files | inspected | Only the two owned files appear as untracked in the shared checkout. |

## Decisions

- Preserve two rounds, one request per task, two complete first-round responses in pair requests, ten ontology categories and typed semantic records.
- Reuse `evidenceSelections` and `facts` as model-authored support; source spans/locations are program-resolved provenance, never guessed model IDs.
- Target IDs: `ontology-source-first-input-v1`, `ontology-response-v2`, `ontology-profile-v2`. Old v1 responses remain read-only under their original contract; no mixed v1/v2 pair.

## Blockers

- None for design. No runtime or semantic validation is claimed.

## Exact next action

- Parent integrates this target contract into the broader remediation design and later implementation plan. No implementation, test, analyzer, or model run is authorized for this subtask.

## Resume checks

- Recheck `git status --short`; reread this file and the target document before continuing.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-response-contract.md` and owning plan integration.
- Remaining issues: owning plan/backlog.
- Verification and output references: this progress file while the plan remains active.
