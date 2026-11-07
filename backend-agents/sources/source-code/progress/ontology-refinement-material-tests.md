# Progress: ontology-refinement-material-tests

- Status: COMPLETE
- Agent role: T02/T05 direct material and citation-boundary tests
- Model: GPT-5 subagent
- Started: 2026-10-23
- Last updated: 2026-10-23 (T05 wire-contract additions)
- Scope: Add only the direct `OntologyRefinementMaterial` tests and `refinement-v1/material-*` fixtures requested by the parent task.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T02/T05)
- Approved inputs: Existing `OntologyUseMaterials`/`OntologySourceSupport` contracts, frozen first-batch LOCAL request/source-map artifact references, and the plan's T02/T05 acceptance rules.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared checkout

## Completed

- Read root and source-scoped instructions, the T02/T05 plan sections, and the existing material/source-support code.
- Proposed the package-private `projectBlocks` and `locateQuote` test seam to the parent in commentary; the native parent-message API does not accept messages to the ancestor thread.
- Added twelve direct material/citation tests and six compact `material-*` fixtures. The local fixture is projected from the actual first-batch LOCAL `B1359` body/source-unit/source-map rows; the registered-metadata fixture is a finite projection of the actual `B10`/`S5243` rows with the real trimmed `sourceRange` shape. The new wire fixture only supplies a finite BUILD menu and reuses the local material input/source map.

## Current state

- The test class uses reflection and generic JSON rows so it does not depend on the future nested value types. Missing class or helper produces an explicit `AssertionError`.
- Tests cover projection seam boundaries, UTF-16 offsets, physical/use separation with shared-body identity, ambiguous duplicate quotes without an invented location hint, nonzero projected-to-physical offset translation, unique registered-hint preservation, diagnostic/registration exclusion with business-condition retention, BUILD wire body/use deduplication and selected-range locality, complete candidate facets, closed task-scoped `objects`/`links` Schema properties, PATCH target/preimage/allowed-field boundaries, frozen normal model configuration, and exact PreparedRead/request measurements.

## Changed files

- `progress/ontology-refinement-material-tests.md`
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterialTest.java`
- `src/test/resources/refinement-v1/material-local.json`
- `src/test/resources/refinement-v1/material-utf16.json`
- `src/test/resources/refinement-v1/material-quotes.json`
- `src/test/resources/refinement-v1/material-nonzero-source-start.json`
- `src/test/resources/refinement-v1/material-registered-metadata.json`
- `src/test/resources/refinement-v1/material-wire.json`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | PASS | Pre-existing root changes preserved; no source-code edits before this progress file. |
| JSON parse of `src/test/resources/refinement-v1/material-*` | PASS | All six material fixtures parse; `material-wire.json` has two candidate menu rows and four registered source menu rows. |

## Decisions

- Keep the test class in `analysis.knowledge` as requested and invoke static package-private `projectBlocks(ObjectNode,ObjectNode)` and `locateQuote(ObjectNode,String,String)` reflectively so missing implementation fails as a clear `AssertionError`.
- Model the duplicate-quote fixture with two registered physical `readingBlocks`/`sourceLocators`; an empty or unregistered path-style hint must retain both candidates, while only a registered `sourceRef#blockRef` hint may select one physical location.
- Keep the two same-file quote segments physically adjacent: `S-quote-second` uses `sourceStartOffsetUtf16=15` and its source locator length is 31. The real gap case belongs to `material-local.json`.
- Keep a separate nonzero-source-start fixture where the quote is at projected offset 1 and physical offset 101 (`sourceStartOffsetUtf16=100`); the test requires both values to remain distinguishable.
- Keep `material-registered-metadata.json` faithful to the actual first-99 LOCAL `B10~1`/`S5243` rows: `originalBodies=[]`, `readingBlocks[].sourceRange` has only projected start/length, and physical path/SHA/start/text come from `bodyOrigins`/`sourceLocators`; the method quote at projected 19 must resolve to physical 466 (`447+19`).
- Keep `B1359~1` shared by two source units and assert both its body identity and the two separate source navigations (`S5027`/`S5028`); this does not claim request-level deduplication.
- Keep the business-condition row backed by `B-condition` plus its `readingBlocks`/`sourceLocators` mapping, and assert the resulting `B-condition~1` row retains `S-condition`, so the diagnostic exclusion test cannot pass from an ungrounded body.
- Add only the package-private static `prepareWire(ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task)` seam; require its result to expose `request()` returning the existing `StructuredModelRequest`, plus `input()`, `schema()`, and `presentedUtf8Bytes()` measurements matching that request.
- Treat the wire task menu as arrays of short-keyed candidate/source rows so duplicate menu keys are testable. Source rows use registered `sourceRef`/`blockRef` and `sourceTaskRef`; no synthetic `availableCandidates` producer field is introduced.
- In the model-facing BUILD input, keep each `sourceUses` row keyed by its `sourceRef`, `useRefs`, and `blockRefs`, with each `blocks[]` row carrying the task menu short key plus its registered `blockRef`/`bodyRef`. The long `sourceMap.sourceKey` remains program-side provenance and may remain in historical candidate `sourceFacets`; it is excluded from `sourceUses`/`sourceBodies` so it cannot be mistaken for a per-block evidence key.
- BUILD input must contain unique `sourceBodies`, separate `sourceUses`, and complete candidate `record`/`sourceFacets`; diagnostic, registration, P02 `bodyStore`, and `sourceUnits` fields remain program-side. An unselected malformed source unit/reading block is injected into the actual input and must not block preparation; selecting its missing body must reject.
- PATCH input carries exact target/preimage/allowed fields/named errors, while its output Schema omits whole `before`/`after` material; round four, fast mode, unknown target, unregistered source, duplicate menu keys, and out-of-scope source task are rejected before any Provider.
- Wire candidates use the existing `objects` category; owner information remains in `owners` and `role: OWNER_CONTEXT`, never as a new `OWNER` output category. BUILD record kinds are exactly `objects` and `links`, and the Schema assertion checks only common root properties plus object closure.
- Do not run Maven, compilation, tests, model calls, or heavy verification; the parent owns RED and serialized verification.

## Blockers

- The production `OntologyRefinementMaterial` currently has the T02 projection helpers but not the new `prepareWire` seam and `PreparedRead` contract; the four T05 tests intentionally fail with a clear missing-helper assertion until the parent adds that seam.

## Exact next action

- Parent should run the authorized compile/RED and later serialized verification; this subtask does not run Maven, compilation, or tests.

## Resume checks

- Recheck `git status --short` and verify that only this progress file, the requested test class, and `refinement-v1/material-*` fixtures changed.

## Plan closeout destinations

- Durable decisions: T02/T05 material and citation boundary design in the owning plan/module.
- Remaining issues: Parent-owned implementation and RED/GREEN verification.
- Verification and output references: Parent's serialized test evidence.
