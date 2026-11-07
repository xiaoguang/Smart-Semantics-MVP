# Progress: scoped relation semantic follow-up design

- Status: COMPLETE
- Agent role: design and verification planning only
- Model: current conversation; no delegated or business model starts
- Started: 2026-11-03
- Last updated: 2026-11-03
- Scope: two inventory composition candidates, operation-scoped facets, historical review handoff
- Owning plan: docs/plans/evidence-ontology-scoped-relations-implementation.md; preserve its completed limited delivery
- Approved inputs: existing production v28, saved request/raw/response/review, frozen source, four fixes and three adopted pairs
- Current branch/worktree: existing shared worktree; unrelated changes preserved

## Completed

- Read current scoped design, delivery, adoption/facet implementation and direct tests.
- Confirmed existing typed review can adopt an evidenced leaf, but old string facets lack operation/evidence bindings.
- Confirmed historical supplemental review lacks independently attributable acceptance; it cannot be promoted mechanically.

## Current state

Bounded successor design and validation plan written and documentation checks passed. No Java, resource, configuration or historical artifact changes in this task.

## Changed files

- This progress file.
- docs/modules/evidence-ontology/scoped-relation-refinement.md: successor design section 12 and current version facts.
- docs/plans/evidence-ontology-scoped-semantic-followup-validation.md: four-step bounded validation plan.
- docs/plans/evidence-ontology-scoped-relations-implementation.md: successor link, original delivery retained.
- docs/supplements/evidence-to-ontology-improvement-backlog.md: precise open issue and design ownership.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | Read | Existing seven modified Java owners and prior documentation/test work preserved |
| Scoped design/implementation/test inspection | Read | Existing source-review-v1, candidate/operation gates and v1/v2 recipe dispatch identified |
| Documentation diff whitespace and local link checks | PASS | No missing links; successor checkboxes remain unchecked; no test or Java execution |

## Decisions

- No new model, subagent, Java, test or 395-task execution.
- Reuse current first-version ontology and selected provenance; no full history restoration.
- Mechanical provenance repair does not confer semantic acceptance or composition.

## Blockers

- Current stock has evidence but no exact semantic acceptance.
- Serial composition has invalid quotations and unresolved scope.
- Old review qualifications alone cannot supply a reviewer or new accepted business judgment.

## Exact next action

Deliver design and plan. Do not implement until user authorizes.

## Resume checks

Read this file, git status, current scoped design and successor plan before implementation. Implementation requires a subsequent user instruction.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/scoped-relation-refinement.md
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Verification and output references: successor validation plan and existing v28 delivery
