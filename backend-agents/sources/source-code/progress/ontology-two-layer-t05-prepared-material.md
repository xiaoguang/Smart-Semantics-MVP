# Progress: ontology-two-layer-t05-prepared-material

- Status: COMPLETE
- Agent role: T05 prepared-material production implementation
- Model: Terra/xhigh, normal service; fast mode disabled
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyRefinementMaterial`, `OntologyRefinementInput` finite T01/T05/T07 handoff values, refinement prompts, prompt documentation, and this handoff only.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T05)
- Approved inputs: frozen synthetic refinement fixtures and the existing direct T05 tests; no live model or source execution.
- Current branch/worktree: existing shared worktree; pre-existing changes preserved.

## Completed

- Read T05, root coordination, module instructions, `material-wire.json`, and all four final material-wire tests.
- Confirmed the current RED is limited to absent `OntologyRefinementMaterial.prepareWire`.
- Added the selected-material BUILD/PATCH request assembler, real `StructuredModelRequest`, closed response schemas, and the four approved refinement prompt resources.
- Added root-authorized catalog-checkpoint binding and defensive `ReadingResult`/`EffectiveCatalog` value wrappers; reader/publisher integration remains owned by other workers.
- Inspected and corrected the root’s in-flight compile finding: an accidental extra brace before the pre-existing material projection helpers.

## Current state

- Implementation handoff is complete. Root owns the next serial compilation and direct test run.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementInput.java`
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java`
- `src/main/resources/prompts/evidence-ontology/refinement-v1/{common,build,patch,output}.zh.txt`
- `docs/modules/evidence-ontology/prompts.md`
- `progress/ontology-two-layer-t05-prepared-material.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Root-owned | Per coordination, root performs serial compilation and tests. |

## Decisions

- Reuse existing continuous registered-block validation; no source I/O, model invocation, runtime registry, or overlay change.
- The later typed seam will be public and explicit about requiring an already verified source recipe.
- The typed seam does not claim path/hash metadata proves source bytes; formal callers retain the frozen-Reader verification responsibility.
- `prepare(input, task, source)` rejects when `Task` has no already verified private source recipe; it does not perform an implicit source lookup.

## Blockers

- Root serial compilation and the four direct material-wire tests remain pending; this worker did not run them under the assigned verification lease.

## Exact next action

- Root: compile current sources, then run the four `OntologyRefinementMaterialTest` wire methods and directly related input/catalog tests.

## Resume checks

- Re-read the root coordination inbox before every edit, verification, and handoff.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/prompts.md` and T05 production APIs.
- Remaining issues: root integration/verification lease.
- Verification and output references: root’s `verification/t01-t02-t05-current/` receipt after serial compilation and direct tests.
