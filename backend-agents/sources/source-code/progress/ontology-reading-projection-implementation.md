# Progress: ontology-reading-projection-implementation

- Status: COMPLETE
- Agent role: T04 actual-shape correction and T06 deterministic reading-projection implementation
- Model: Terra/xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: Existing refinement overlay, new package-private reading projection, and the two assigned evidence-ontology module documents only
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T04 actual shape and T06)
- Approved inputs: Frozen synthetic overlay and projection fixtures plus their direct behavior contracts; no generative-model input or output is planned
- Current branch/worktree: Existing shared Codex branch; dirty worktree preserved

## Completed

- Read the source-agent instructions, root coordination inbox, owned kernel/tests/fixtures, and existing T04 handoff.
- Confirmed the root owns serial compilation and all test execution; no build or test command will be run by this worker.
- Corrected T04's exact plural typed owner/ref fields and lossless nested-property merge behavior in the owned overlay.
- Added the package-private `OntologyReadingProjection.projectWire(ObjectNode)` kernel and documented its bounded input/output/limits.

## Current state

- T04 uses only closed, category-specific plural ownership fields; no recursive reference replacement was added.
- T06 projects only explicit document/line/relationship registrations into one reading structure. It has no public wrapper, publication/reopen use, or HTML renderer wiring.

## Changed files

- `progress/ontology-reading-projection-implementation.md` — this active handoff.
- `progress/ontology-refinement-overlay-implementation.md` — T04 actual-shape handoff update.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlay.java` — T04 actual-shape correction.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReadingProjection.java` — new T06 package-private projection kernel.
- `docs/modules/evidence-ontology/corrections.md` — actual T04 typed-field and nested-property boundary.
- `docs/modules/evidence-ontology/candidate-graph-view.md` — actual T06 input/output/known-limit documentation.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Per coordination | Root owns serial compilation and direct test execution. |

## Decisions

- No live/model/customer action and no generative content are involved.
- The projection remains a package-private static Jackson-tree kernel; later typed/publication wiring is out of scope.

## Blockers

- None for this owned implementation slice. Root-owned serial verification remains pending before it can be considered integrated.

## Exact next action

- Root: serially compile and execute the direct T04/T06 contracts, then inspect the formal typed/publication consumers before any later wiring task.

## Resume checks

- Read the root coordination inbox before each edit, verification, and final handoff.
- Preserve all unrelated dirty-worktree changes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/corrections.md` and `candidate-graph-view.md`.
- Remaining issues: Typed formal wrapper, publication and renderer wiring are later tasks.
- Verification and output references: Root serial verification receipts (not run by this worker).
