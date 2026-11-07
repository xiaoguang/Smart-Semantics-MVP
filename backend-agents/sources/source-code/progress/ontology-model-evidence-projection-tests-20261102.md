# Progress: Ontology model evidence projection tests

- Status: COMPLETE
- Agent role: Luna test design
- Model: Luna
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: Add one focused reflective test class for the pure model-evidence projection and this independent progress record. No production changes and no Java compilation or execution.
- Owning plan: docs/plans/evidence-ontology-current-thin-production-implementation.md, first-layer model-evidence projection checklist item.
- Approved inputs: Parent task contract; docs/modules/evidence-ontology/production-closeout-design.md; current assembler, wire-contract, and request-factory field names.
- Current branch/worktree: Shared parent worktree; preserve unrelated and pre-existing changes.

## Completed

- Read the scoped AGENTS.md, progress template, owning plan section, projection insertion point, and current input field producers/consumers.
- Confirmed the insertion point is the pure model-input projection after valid task input assembly; tests do not construct a business interpretation or Candidate.
- Recorded parent-measured existing `technicalGaps` sizes across the four kinds: 772, 4,058, 1,245, and 2,210 bytes. These are KB-scale diagnostic blocks; the tests will not claim MB-scale or whole-request savings.
- Added seven short direct tests in `OntologyModelEvidenceProjectionTest`; the proposed class/result seam is accessed reflectively so the missing production implementation is the direct RED.

## Current state

- Test file and independent progress record are saved for parent RED execution.
- Synthetic input uses neutral task/body/source-unit/use/necessary-link/prerequisite fields; it asserts deterministic projection mechanics, not business meaning.

## Changed files

- progress/ontology-model-evidence-projection-tests-20261102.md
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyModelEvidenceProjectionTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Java compile/test | Not run by explicit instruction | Parent will run the direct RED selector against the proposed seam. |

## Decisions

- Only `PARTIAL_NAVIGATION` with `preparationImpact=PARTIAL_INDEX`, positive integral count, closed fields, and unique valid reference arrays is eligible for reduction.
- Preserve true `MISSING_SOURCE_LITERAL`, unknown/extended/malformed diagnostics, and valid partial-navigation gaps whose current navigation intersection is empty.
- Keep input content outside `technicalGaps` byte-for-value equivalent; include canonical original/projected gap hashes and task-scoped receipts.
- No fixture reuse requiring source analysis, no Provider/network calls, no real business assertions, and no projected savings estimate beyond the measured diagnostic sizes.

## Blockers

- None for test writing. Compilation and RED execution are owned by the parent.

## Exact next action

- Parent runs `OntologyModelEvidenceProjectionTest` as the direct RED selector and implements the production seam separately.

## Resume checks

- Re-read this progress record and inspect only the two owned files before any follow-up.
- Do not run Java commands; parent owns verification.

## Plan closeout destinations

- Durable contract: docs/modules/evidence-ontology/production-closeout-design.md (parent-owned).
- Remaining issues: docs/plans/evidence-ontology-current-thin-production-implementation.md (parent-owned).
- Verification and output references: parent implementation progress record.
