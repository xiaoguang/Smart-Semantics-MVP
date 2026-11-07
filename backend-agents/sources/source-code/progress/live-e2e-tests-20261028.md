# Progress: live v2 refinement schema size and replay tests

- Status: IN_PROGRESS
- Agent role: Direct production-builder and scripted E2E tests; no production edits
- Model: GPT-6
- Started: 2026-10-28
- Last updated: 2026-10-29
- Scope: Test compact v2 schema behavior against 416 synthetic long source keys and retain scripted v6/v7 refinement E2E coverage, including the actual CLI artifact route for the completed v7 run. A proposed two-locator physical-source deduplication test remains deferred by root.
- Owning plan: `docs/plans/evidence-ontology-live-e2e-20261028.md`
- Approved inputs: Root approved opt-in shared-enum `$defs`/`$ref` factoring with old v2 schemas unchanged; marker is private `schemaEncoding:"shared-enum-defs-v1"` in v7/v15; only synthetic source data in the direct sizing fixture. Root owns serial execution of the full E2E.
- Current branch/worktree: Shared source-code workspace; preserve all pre-existing changes.

## Completed

- Read scoped `AGENTS.md` and traced `OntologyRefinementMaterial.prepareV2`, response schema generation, task source keys, Overlay consumption, and provider schema forwarding.
- Confirmed repeated enums are generated from `TaskSpec.sourceKeys()` and recur in nested support/read-request/issue schema positions. V2 input and response keys remain physical/canonical, so factoring only the schema can preserve the response wire.
- Confirmed `OntologyUseWireContract` already produces and gates finite `$defs`/standalone `$ref` schemas; OpenAI and Codex provider paths forward the schema as supplied.
- Added `OntologyRefinementSchemaEncodingV2Test` with 416 generated `locator-<64 hex>` keys, synthetic source text, a full-support slot and a two-key-support slot. It checks schema bounds, exact global and per-slot enum membership, accepted/rejected known and unknown keys, marker replay in `PreparedRead.sourceMap`, unknown-marker rejection, and markerless inline schema behavior. Request size is checked by exact accounting of unchanged input/instructions and the schema-byte delta, not an arbitrary total cap.
- Root confirmed the isolated direct RED: 3 tests, 2 failures, 0 errors. The marked builder emitted no `$defs`, and an unknown marker was accepted. Markerless size/shape and the validation cases passed. Terra implemented the factoring. Root's first GREEN attempt compiled production and ran 3 tests with 1 failure: only an arbitrary complete-request `<200000` cap failed at 266347 bytes. The synthetic 416-key input repeats source keys in `sourceUses` and in both slot role lists, so the full request is legitimately larger than that guessed cap even after schema factoring. This is a fixture-budget mistake, not a schema-size defect. Replaced the cap with exact byte accounting: input and instructions must stay identical, marked size must equal markerless size minus old schema bytes plus new schema bytes, and marked request must be smaller. The 80,000-byte schema cap and membership/validator assertions remain. Root will verify the latest test; I ran no command after the correction.

## Current state

Added a separate v7 one-task plan to `OntologyBusinessViewNonzeroV2RuntimeE2ETest`, cloned from its existing one-source fixture. It retains the v6 two-task positive path, executes the v7 fast BUILD, checks captured material-v2/response-v2 and compact `$defs`, verifies the private reading-evidence source-map marker and persisted schema, then reopens with a fresh source-aware `OntologyArtifactReader` and checks the slot-bound proposal remains `NOT_ADOPTED`. Root owns E2E verification after preflight. The direct sizing test uses no real or business raw.

Root identified an important coverage gap: the existing `ONTOLOGY_VIEW_HTML` CLI invocation is for the v6 run only; v7 was checked with a manually constructed fresh Reader. Added one actual `artifact --key ONTOLOGY_VIEW_HTML` invocation for the finished compact v7 run and assertions that its browser dataset includes the LOCAL entity and non-adopted v7 proposal without private raw/source-map data. This new assertion has not been compiled or run. Wait for root's current CLI failure diagnostic before verification.

Root requested a separate synthetic display regression while its live CLI export runs. Added pure projection assertions that derive a metric label only from the stored `businessQuestion`, derive a formula label only from a saved expression, keep operator/explanation and operand binding fields distinct, and construct `scope.view.graph` from exact object membership and explicit relation keys. An explanation-only metric must remain without a formula label. The scope fixture proves an unselected relation sharing a scoped endpoint exists in the global graph but is excluded from the scope graph. Added renderer assertions that preserve safe metric fields, retain a supplied exact scope graph, and drop private raw, absolute/relative paths, evidence, and source refs. Formula expression and formula explanation have separate expectations; explanation-only input must not become a formula label. These are test-only edits; no production/template edits or Maven/test execution. Root owns serial RED observation.

Root also obtained a real V7 artifact reopen failure: replayed source-review location registration arrays were complete sets but appeared in a different order across JVMs. Added a separate direct-comparator test design against the package-visible `OntologyArtifactReader.sameV2ReadingReplay(replay, saved)` seam; it uses neutral location strings and a no-I/O Reader construction, not the full Reader or source artifacts. The positive case permits only a paired complete hint permutation with `blockRef` matching the first block; negatives preserve strictness for file/hash/range/quote/source-key drift, incomplete/duplicate/cross-paired registration hints, inconsistent first block, non-candidate same-path rows, and reordered business records/operands. The extension also covers partially reviewed candidates (a physical receipt with remaining unsupported evidence) and state drift rejection; ambiguous `#` concatenation collisions must fail instead of guessing a source/block split. No tests have been compiled or run; root owns serial RED/GREEN.

Added the v2 quote-order control using the confirmed package-visible `OntologyRefinementMaterial.locateQuoteV2(sourceMap, quote, hint)` seam and the existing neutral two-registration material fixture. It asserts output registration order follows `sourceMap.readingBlocks` and changes predictably when that list is reversed, while the v1 `locateQuote` call still returns the exact physical location and remains non-mutating. This change has not been compiled or run.

The normal Maven test lifecycle was stopped at root's direction after it started compiling all 606 main sources while a 12 GiB preflight was running. This did not reach test compilation and is not a RED. The isolated W workflow direct-compiled only the new test and ran only its Surefire selector; root independently ran that same selector.

Root deferred testing or implementing v7 physical-source deduplication while the current live v7 preflight completes. The motivating observation is that `verifyScopedRefinementTasks` appears to materialize an original body and origin per selected locator even when two issued locators resolve to the same verified `(path, sha256)`. This is not yet established as the dominant memory cost, so the active E2E, production wire, and green snapshots remain unchanged.

If resumed later, the narrow experiment should select two distinct issued `LOCATOR_SLICE` entries from one source-menu receipt with the same verified path/hash, distinct `sourceRef` values, and independent exact UTF-16 ranges. Assert two reading blocks, source units, and model-visible slices retain their range/quote hashes. Keep v6's per-locator originals as the control; measure whether v7 can use one shared original body/origin and deterministic `originalBodyRef` while preserving fresh-reader replay. Do not assume same-content/different-path sources should merge unless the real issued fixture provides that case. Any SHA/range tamper assertion must cross an existing validation boundary, not rely on fabricated menu claims. No such fixture or test was added in this work unit.

## Changed files

- `progress/live-e2e-tests-20261028.md` — current task scope and findings.
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementSchemaEncodingV2Test.java` — direct synthetic schema-sizing regression.
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateViewTest.java` — source-scope graph closure and neutral metric question/formula projection regression.
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessViewRendererTest.java` — safe metric detail fields and scoped graph browser projection regression.
- `src/test/java/org/sourceanalysis/app/runtime/OntologyArtifactReaderV2ReplayComparisonTest.java` — neutral direct V2 replay comparator regression for complete registration-hint order variation and strict semantic drift.
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterialV2Test.java` — stable v2 quote-order regression with the existing neutral two-registration fixture and unchanged v1 quote-entrypoint control.
- `src/test/java/org/sourceanalysis/app/artifact/OntologyBusinessViewNonzeroV2RuntimeE2ETest.java` — v7 marker publication and fresh-reader replay using the existing one-source fixture; v6 coverage remains.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source inspection (`sed`/`rg`) | Completed | Confirmed builder, Overlay, and existing provider support for `$defs`/`$ref`. |
| `mvn -Dtest=OntologyRefinementSchemaEncodingV2Test test` | Blocked before compile | Maven had no configured JDK 17 toolchain. |
| `mvn -t .mvn/toolchains.local.xml -Dtest=OntologyRefinementSchemaEncodingV2Test test` | Stopped before test compile/run | Root stopped full-module recompile of 606 sources; not a test result. |
| Direct JDK 17 `javac` of `OntologyRefinementSchemaEncodingV2Test.java` into W scratch `build/test-classes` | Passed | Compiled only the new test against existing W classes/dependencies. |
| W scratch Surefire selector `OntologyRefinementSchemaEncodingV2Test` | Valid RED (root also ran it) | 3 tests, 2 failures, 0 errors: missing marker-selected definitions and unknown-marker rejection. Markerless and schema-validation cases passed. |
| Root's first GREEN attempt after production factoring | Partial; one fixture-budget failure | 3 tests, 1 failure at the arbitrary total request cap; actual was 266347 bytes. Factoring and schema validation assertions passed. |
| Exact byte-accounting correction and v7 E2E delta | Root-owned verification | Root owns serial verification; preserve the active test-source snapshot while the live preflight runs. |
| Actual v7 `ONTOLOGY_VIEW_HTML` CLI artifact assertion | Pending | Added after root found the v7 path was only verified through a manually constructed Reader. No compile/run until root finishes diagnosing the live CLI failure. |
| Fresh metric/scope display counterexamples | Pending | Synthetic assertions added in the direct projection and renderer tests; formula explanation is not accepted as a formula. Root owns the serial targeted RED while export 45467 is running. |
| V2 replay registration order comparator | Pending | Neutral direct comparison seam test prepared for same-physical-source proof; no full reopen, source artifact, or model run. Root owns serial test execution. |

## Decisions

- Factor repeated enums only under the explicit frozen marker; do not translate source keys or alter input/response fields.
- Keep markerless v2 inline schema behavior unchanged.
- Use generated synthetic identifiers and one generic body; do not inspect or copy real business raw.
- Test marker publication/replay through the existing v7-capable scripted E2E rather than building a separate 416-source publisher pipeline.

## Blockers

- Root owns the live CLI export and serial targeted RED for the synthetic metric/scope display tests. Physical-source deduplication remains deferred pending a separate decision.

## Exact next action

Wait for root to finish export 45467, then run only the direct display-test selectors under root's serial workflow. If physical-source deduplication is resumed later, first confirm the actual issued menu has two distinct locator entries with matching verified path/hash and independent ranges; establish a bounded RED before any production change.

## Resume checks

- Recheck `git status --short` and preserve shared edits.
- Read Terra's production changes before asserting exact persistence/replay fields.
- Do not start a module lifecycle compile or full E2E while root's preflight is active.

## Plan closeout destinations

- Durable decisions: owning evidence-ontology plan/module documentation.
- Remaining issues: owning backlog or delivery progress.
- Verification and output references: root's isolated direct RED and serial full E2E logs.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
