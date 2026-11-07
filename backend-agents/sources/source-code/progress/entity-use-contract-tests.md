# Progress: entity-use-contract-tests

- Status: COMPLETE
- Agent role: Direct contract-test author for the private entity/use two-stage experiment
- Model: GPT-5
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Only the private experiment test and this progress handoff
- Owning plan: Entity/use two-stage experiment approved in `docs/modules/evidence-ontology/entity-use-two-stage-experiment-20261018.md`
- Approved inputs: The experiment design document and the neutral contract requirements supplied for this subtask
- Current branch/worktree: Shared repository worktree; unrelated existing changes preserved

## Completed

- Read the repository, backend, and source-scoped `AGENTS.md` files and the entity/use experiment design.
- Added a neutral test-only contract fixture covering the A/B minimum dictionaries, metadata assembly, and Schema surface.
- Added RED coverage for exact usage coverage, entity IDs, source-role treatment, technical reading without a subject, entity-only relation endpoints, handoff references, fact-index bounds, category disposition, quantity operand classes, and value summaries.
- Added a byte-preserving `assemble()` regression that compares every `##` source section with the frozen `source-text.txt` bytes while allowing section order changes, plus an explicit ROLE-definition rejection case.
- Added typed `subjectRef` regressions for A unknowns and B ordering claims, and a temporary-directory `verify_preflight` binding/drift test without touching prepared inputs.

## Current state

- The core adapter is currently present and its existing 19 tests pass; the three new contract gaps remain RED until the owner adds typed subject-reference checks and `verify_preflight(directory)`.
- The fixture does not contain business answers, frozen source text, model prompts, or live-provider calls.

## Changed files

- `.workspace/entity-use-two-stage-20261018/test_experiment.py`
- `progress/entity-use-contract-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `PYTHONDONTWRITEBYTECODE=1 python3 .workspace/entity-use-two-stage-20261018/test_experiment.py -v` | RED (expected) | 22 tests ran; 19 passed. A invalid `unknowns[].subjectRef` and B invalid `orderingClaims[].subjectRef` were accepted, and `verify_preflight(directory)` is absent. The source-byte regression and ROLE rejection passed. No full suite or model/network command was run. |

## Decisions

- The minimum contract uses stage labels `A` and `B`; the test keeps the stage API explicit and does not invoke AJV.
- The B auxiliary arrays are the existing contract names `conditions`, `sourceBindings`, `valueStages`, `quantityComparisons`, `valueSummaries`, `orderingClaims`, and `unknowns`.
- Two business scopes point directly to one neutral entity; no `sameAs` field is expected or generated.
- Each usage binding keeps `participantEntityRefs` separate from主体 `entityRefs` and carries one neutral `subjectAssertions` item per bound subject; a participant/subject overlap and an unknown asserted subject are both rejection cases.
- The technical `READING` scope is allowed to have `NO_BUSINESS_SUBJECT`; the `SOURCE` scope must still have a concrete binding.

## Blockers

- The remaining REDs are implementation gaps: typed category/entity validation for `subjectRef` and the new preflight API.

## Exact next action

- Return the direct test command, expected RED result, and the interface clarifications below to the owning agent.

## Resume checks

- Confirm only the two assigned files changed before handoff.
- If the adapter is implemented later, rerun only this test file first; do not run the repository suite.

## Interface questions for the owner

- The tests use stage labels `A` and `B` and expect `schema_for` to return a JSON-Schema-shaped object with `type: object` and the minimum root properties.
- The seven B auxiliary arrays are named `conditions`, `sourceBindings`, `valueStages`, `quantityComparisons`, `valueSummaries`, `orderingClaims`, and `unknowns`; `correctionRequests` is an additional required array.
- The minimum quantity fixture associates a measure to a top-level `valueSummaries` entry through `valueSummaryRef`; if the implementation selects another explicit association, update the implementation contract before changing this test.
- The A Schema test resolves the fixed `usageBindings` scope properties through their `$ref` into `$defs`; it still requires exactly the metadata scope keys and `additionalProperties: false`.
- `verify_preflight` is tested against hashes of the three concrete files (`freeze.json`, `request.txt`, `response-schema.json`) recorded in `preflight.json`; each drift and missing binding must return `False`.

## Plan closeout destinations

- Durable decisions: The experiment design document if the owner accepts any interface clarification.
- Remaining issues: The owning agent's experiment implementation handoff.
- Verification and output references: This file and the direct test command output.
