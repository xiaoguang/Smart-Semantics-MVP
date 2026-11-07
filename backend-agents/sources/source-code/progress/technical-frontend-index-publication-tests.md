# Progress: technical frontend-index publication tests

- Status: COMPLETE
- Agent role: direct Step02 publication test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: add one narrow module-6 canonical publish/reopen RED for the typed frontend HTTP index and its R0/R1 ownership contract. No production code, JDT, Node process, customer Maven, Step04/05, or model execution.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: parent-frozen `FrontendHttpIndexModulePublisher` seam; existing technical artifact query store, policy and prepared-basis fixtures.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout; unrelated dirty changes preserved.

## Completed

- Added a focused canonical-store test for module 6 at an R1 run address distinct from the R0 source-preparation publication.
- The fixture covers typed FILE/request/entry-link/diagnostic data plus wrapper records from which SOURCE_UNIT and COMPONENT_USE rows are derived.
- The test requires HEADER, FILE, SOURCE_UNIT, COMPONENT_USE, HTTP_REQUEST, ENTRY_LINK, and DIAGNOSTIC rows, typed-index round-trip equality, and fail-closed reopen when the expected R1 owner, R0 basis, or controls differ.
- Updated the frontend design with the approved narrow publisher/reopen contract while keeping its implementation status explicitly pending.

## Current state

- The direct RED selector completed once and failed only because `FrontendHttpIndexModulePublisher` is not present yet; no test method ran.

## Changed files

- `docs/modules/technical-analysis/frontend-http-discovery.md`
- `progress/technical-frontend-index-publication-tests.md`
- `src/test/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryAgentTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Existing dirty work preserved. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryAgentTest.java docs/modules/technical-analysis/frontend-http-discovery.md progress/technical-frontend-index-publication-tests.md` | passed | No whitespace issues. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalArtifactQueryAgentTest#frontendHttpIndexModuleSixPublicationReopensTypedRowsBoundToR0AndR1 test` | expected compile-time RED, exit 1 | Exactly 3 `testCompile` errors, all the missing `FrontendHttpIndexModulePublisher` type (import at test line 26 and use at lines 259–260). No test method ran. Maven total time: 21.810 seconds. |

## Decisions

- Keep this test at the canonical module-store seam; the formal Agent/READY/JDT acceptance remains a separate next test.
- Publisher constructor receives only `CanonicalModuleArtifactStore`; `publish(address, basis, controls, index)` returns the named module reference, and `reopen(reference, expectedR1RunId, expectedR0Basis, expectedControls)` returns the typed index.
- COMPONENT_USE is deterministically derived from already-saved request instance/wrapper data; do not add a second frontend model.

## Blockers

- None; the exact compile-time RED was handed to Terra for the smallest publisher implementation.

## Exact next action

- Wait for Terra's implementation and parent authorization before any GREEN run; do not run another Maven selector in this task.

## Resume checks

- Re-read this record, check Git status, and confirm the shared Maven slot is free before a build.
- Preserve all unrelated shared-worktree changes and keep this task limited to the named test.

## Plan closeout destinations

- Durable contract: `docs/modules/technical-analysis/frontend-http-discovery.md`.
- Remaining implementation: Terra owns the frontend module-6 publisher and typed reader; the READY real-Agent R1 test remains a separate next task.
- Verification and output references: this progress record and parent handoff.
