# Progress: current view binding and projection design

- Status: COMPLETE (design only; implementation not started)
- Agent role: Design and read-only verification
- Model: Current primary agent
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: Documentation only. Separate endpoint correspondence, content ownership and relationship identity; define finite adoption, field projection and graph consumption.
- Owning plan: docs/plans/evidence-ontology-current-view-binding-thin-remediation.md
- Approved inputs: Existing v11 semantic handoff, v12 view, saved review and four PATCHes; specified v6 reference for comparison only.
- Current branch/worktree: Existing codex/technical-analysis-cli-vue-deps; preserve all pre-existing changes.

## Completed

- Read current Runtime, Import, Publisher, Reader, store contract and relevant test entry points.
- Confirmed five necessary production files for a later implementation; no Context/Executor/Renderer change required by design.
- Confirmed old v12 replay requires preserving its original lossy public projection; the new path must be versioned.

## Current state

Combined design and validation plan written and linked from the owning production design, README and Backlog. The delivery record now explicitly separates the old38 v6 checks from the newly discovered field-consumption/graph gaps. No implementation, tests, model requests or Java execution occurred.

## Changed files

- docs/plans/evidence-ontology-current-view-binding-thin-remediation.md
- docs/modules/evidence-ontology/business-view-derivation.md
- docs/modules/evidence-ontology/README.md
- docs/reviews/evidence-ontology-separated-handoff-delivery-20261031.md
- docs/supplements/evidence-to-ontology-improvement-backlog.md
- This progress file.

## Verification

- Read-only source and actual request/answer/view inspection; no tests, Java execution, model requests or publication.
- Before/after1162 source/test/resource/build files match, aggregateSHA f33b0c77552d7f6f7f0f6388c7994cf459ef6aa788c65a4f999c075830ad2c23.
- Actual HTML SHA remains20be91cd98ad126bbe43b6e8bdca452068667f059385904ae08bfd525f7165cc.
- All local links in the new plan resolve. No production verification is claimed by these documentation checks.

## Decisions

- Reuse signed v11; do not reseal history or rerun395 tasks.
- Proposed new adoption plan and view version; old raw records, proposal state, source verification and budgets remain unchanged.
- Unproved content ownership stays deferred; independent valid endpoint bindings may proceed.

## Blockers

- None for writing the design. The source scope of the three stock parent proposals is not yet proven to imply the old parent scope.

## Exact next action

Deliver the design for review. Do not implement or launch a new run without a subsequent implementation instruction.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-view-derivation.md and the owning plan.
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md.
- Verification: document delivery and unchanged-source digest comparison.
