# Progress: technical R1 READY Agent tests

- Status: IN_PROGRESS
- Agent role: direct R1 lifecycle test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: add one direct RED test for READY collect-code execution through the real configured Agent path, publishing and reopening R1 readiness, disabled frontend module 6, Step02, and Step03; stop before Step04/05.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: parent-frozen package-private `TechnicalAnalysisConfiguredRuntime.execute(..., Function<JavaCompilationEnvironment, JavaCodeSession> sessionOpener)` test seam; owned synthetic R0 and valid external compilation-input fixtures; frontend disabled mode publishes an explicit empty/closed index.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout; preserve shared dirty worktree changes.

## Completed

- Added `TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsR1FrontendAndStep02Step03ThroughTheAgent` using the real prepared-source and queued Agent/run-store path with a deterministic in-memory Java session opener.
- Added the durable READY lifecycle acceptance contract to `docs/modules/technical-analysis/cli-and-runtime.md`.

## Current state

- Test-only RED is written; no production code changed. The targeted selector is next, after parent confirmed module-6 GREEN and released the Maven slot.

## Changed files

- `progress/technical-r1-ready-agent-tests.md`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Shared checkout is broadly dirty; changes preserved. |
| `git diff --check -- docs/modules/technical-analysis/cli-and-runtime.md progress/technical-r1-ready-agent-tests.md src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java` | passed | No whitespace errors. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsR1FrontendAndStep02Step03ThroughTheAgent test` | expected compile-time RED, exit 1 | One `testCompile` error: missing six-argument `TechnicalAnalysisConfiguredRuntime.execute(..., Function<JavaCompilationEnvironment, JavaCodeSession>)`; JUnit method did not execute. Total Maven time: 23.728 seconds. |

## Decisions

- Reuse the real source-preparation and filesystem Agent/run-store path; inject only a deterministic `JavaCodeSession` at the frozen runtime seam.
- The frontend-disabled path must still persist a typed empty/disabled module-6 index. Assertions will validate outer R0 ownership and R1 ownership of readiness, frontend, application discovery, and navigation; persistence and reading-material outputs must remain absent.

## Blockers

- The runtime injection overload and READY R1 orchestration are not implemented yet; the expected compile-time RED was handed to root and Terra. The empty Step03 fixture proves lifecycle wiring only, not non-empty Controller→Service navigation.

## Exact next action

- Wait for Terra's runtime overload/R1 implementation; after its GREEN build, coordinate the slot, rerun only the named selector, then add the separately requested Controller→Service fixture test.

## Resume checks

- Re-read this record and inspect the shared worktree before edits or builds.
- Preserve unrelated existing changes; do not run customer Maven/JDT or model/provider execution.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining issues: formal R1 orchestration implementation is owned by the root/Terra.
- Verification and output references: this progress record and parent handoff.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
