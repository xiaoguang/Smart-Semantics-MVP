# Progress: T06 business reading projection tests

- Status: COMPLETE — RED tests handed to root
- Agent role: bounded T06 test author; test and fixture only
- Model: inherited existing execution seat
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: Add the five direct T06 behavior tests and one synthetic effective-catalog fixture. No production implementation, build, test, model, source scan, or generated business content.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T06)
- Approved inputs: repository and source-scoped `AGENTS.md`; T06 plan section; `OntologyRefinementOverlayTest` and `overlay-baseline.json`; layered architecture and business-ontology projection contracts.
- Current branch/worktree: Shared dirty worktree preserved; this handoff, `OntologyReadingProjectionTest.java`, and `projection-baseline.json` are the T06 projection test artifacts. The separate private-import diagnostic has its own handoff.

## Completed

- Added a reflection-backed test seam for the package-private static API `OntologyReadingProjection.projectWire(ObjectNode effectiveCatalog)` returning `ObjectNode`.
- Added five behavior tests for document/detail resource links, row-granular same-product joins, transfer warehouse roles, object/relation detail explanations, and graph isolation/name behavior.
- Strengthened the document/detail test so graph nodes exclude detail rows, graph edges display the owning document as `from`, and each product/warehouse/source/quantity edge retains its original `lineRef`; relation detail still preserves the original line-level `from`.
- Added a clearly marked `SYNTHETIC` fixture with no customer IDs or business conclusions; all expected links and issues use test-local keys.
- The tests turn a missing class or missing method into `AssertionError` so a compilation error cannot be mistaken for RED.

## Current state

The T06 test contract is written and awaits root-owned serial targeted execution after the production projection seam exists. The requested no-build/no-test scope was followed, so no RED command was run here.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyReadingProjectionTest.java`
- `src/test/resources/refinement-v1/projection-baseline.json`
- `progress/ontology-reading-projection-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Build, compilation, Java tests | Not run by task scope | Root owns serial targeted verification; no test/build command was started. |
| Scoped file inspection | PASS | New test and fixture paths match the T06 plan and fixture root. |

## Decisions

- The test adapter accepts one effective catalog wire and asserts the derived projection. It does not encode production business names, row IDs, or hard-coded semantic repair rules.
- Detail rows keep explicit `productRef`, warehouse role refs, `sourceLineRef`, and `quantityRef`; the same row keys are used to prove that a shared product does not create a Cartesian join.
- Missing roles are represented as an isolated relation plus a readable issue. The projection may show the record in diagnostics, but it must not emit a graph edge for it.

## Blockers

- Production `OntologyReadingProjection` and its `projectWire` helper are not present in the current source tree; this is the intended RED boundary and is handled with reflection.

## Exact next action

- Root should run only this class or individual methods serially once the implementation is available, then report the actual failure/pass mode. Do not treat missing-class AssertionError as a compilation failure.

## Resume checks

- Re-read this handoff and inspect only the three files listed above. Preserve unrelated worktree changes and do not run broad suites.

## Plan closeout destinations

- Durable decisions: T06 projection contract in the test and synthetic fixture.
- Remaining issues: production projection implementation and formal integration remain root/implementation scope.
- Verification and output references: root-owned targeted test receipt; this task intentionally has no local test receipt.
