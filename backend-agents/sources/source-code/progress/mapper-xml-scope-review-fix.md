# Progress: mapper XML scope review fix

- Status: IMPLEMENTATION_COMPLETE_AWAITING_ROOT_VERIFICATION
- Agent role: Terra production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Restrict `OntologyEvidenceHydrator.persistence()` to material-statement mapper XML roots and their declared resource-dependency closure. No tests, documentation, build, model, network, or commit work.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md (P02 / G1)
- Approved inputs: Frozen persisted index metadata; root-provided RED receipt `verification/xml-scope-review-red-v1-receipt.json`.
- Current branch/worktree: Existing source-code worktree; unrelated work preserved.

## Completed

- Confirmed the root-owned RED receipt: selected invoice mapper hydration incorrectly included unrelated inventory XML.
- Replaced global index-resource copying with a cycle-safe closure rooted in `persistence.statements[].resourceRef`, appended in original index order.

## Current state

- Production change is complete and ready for root serial verification. Original entry resources, selected statements, and bindings are untouched.

## Changed files

- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyEvidenceHydrator.java
- progress/mapper-xml-scope-review-fix.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root-owned RED receipt review | Confirmed | Unrelated `mapper/inventory.xml` was present before this fix. |

## Decisions

- Resource roots come only from the saved statement `resourceRef` values already present in the output persistence material.
- Closure traverses only `Resource.dependencyResourcePaths`; unknown paths are not synthesized and are not appended.
- Final emission retains the immutable index's existing order and only appends missing matching resources.

## Blockers

- Root owns RED/GREEN execution and receipt creation; no local verification run is authorized.

## Exact next action

- Root runs the targeted serial GREEN verification for the mapper XML scope test.

## Resume checks

- Re-read the designated root inbox before any further edit, verification, or handoff.
- Check the targeted GREEN receipt and source diff before changing scope.

## Plan closeout destinations

- Durable decisions: Existing P02/G1 plan and root verification record.
- Remaining issues: None within this production-only subtask.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/xml-scope-review-red-v1-receipt.json` and root-owned GREEN receipt.
