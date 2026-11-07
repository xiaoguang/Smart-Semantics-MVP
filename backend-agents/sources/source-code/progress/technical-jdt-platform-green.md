# Progress: Technical JDT target-platform archive mapping GREEN

- Status: COMPLETE
- Agent role: JDT Core target-platform implementation
- Model: GPT-5.6 Terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Minimal `JdtTargetRuntime` target archive selection, the existing syntax-helper client wiring, current engine/readiness documentation, and the named real-helper integration test only
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md, C2 JDT environment wiring
- Approved inputs: Existing Java 8 and Java 17 homes configured for `JdtSyntaxHelperRealIT`; no customer Maven, JDT, source analysis, or model run
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` in the shared formal `source-code` checkout

## Completed

- Read the scoped repository instructions, target platform RED handoff, current runtime/client implementation, relevant technical-engine design, and shared-worktree status.
- Confirmed the supplied real-helper tests failed at test compilation solely because `JdtTargetRuntime.targetPlatformEntries()` is absent.
- Added the package-private runtime seam, passed its canonical archive result to the existing helper client, and updated the engine/readiness contracts without changing Step03 navigation.
- The coordinator's named Failsafe run passed the three new Java 8/17/missing-platform cases. Its only remaining failure was the pre-existing helper smoke test supplying the tool JDK directory to the v3 helper; its fixture is being corrected to use the configured Java 17 target archive.
- Updated that smoke-test fixture only, preserving its syntax/identity assertions and all production behavior.
- Rechecked the generated Failsafe report after the coordinator's rerun: `JdtSyntaxHelperRealIT` completed 4 tests with 0 failures and 0 errors.
- Audited the scoped source, fixture, durable documentation, status, and whitespace after the coordinator's separate bridge rerun; its generated Failsafe report records the selected workspace bridge case as 1 test with 0 failures and 0 errors.

## Current state

- The helper protocol disables the tool JVM boot classpath. `JdtLanguageServerClient` now supplies `JdtTargetRuntime.targetPlatformEntries()` instead of the target JDK home directory.
- The runtime chooses Java 8-and-earlier `jre/lib/rt.jar` or modular-JDK `lib/jrt-fs.jar`, canonicalizes it, requires a regular file below the canonical target home, and otherwise raises `ENGINE_CONFIGURATION_INVALID` before helper startup.
- The runtime and helper client now share canonical target archive entries. The fixture-only smoke-test correction changes neither production behavior nor its syntax/identity assertions.
- The coordinator is running the broader workspace bridge integration test separately. Its outcome cannot be attributed to, or used to claim completion of, this limited archive-wiring task.

## Changed files

- `progress/technical-jdt-platform-green.md`
- `src/main/java/org/sourceanalysis/app/analysis/code/jdt/JdtTargetRuntime.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/jdt/JdtLanguageServerClient.java`
- `docs/modules/java-code-engines/jdt-engine.md`
- `docs/modules/technical-analysis/java-readiness.md`
- `src/test/java/org/sourceanalysis/app/analysis/code/jdt/JdtSyntaxHelperRealIT.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Broad shared worktree is already dirty; unrelated paths will be preserved. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -Preal-jdt-it -Dit.test=JdtSyntaxHelperRealIT verify` | RED, coordinator | Test compilation reported four missing `targetPlatformEntries()` symbols. |
| targeted diff inspection and `git diff --check` on tracked touched files | clean | The new helper call uses the runtime archive seam; no whitespace diagnostics were emitted. |
| same named Failsafe selector after production wiring | partial GREEN, coordinator | 3 new platform tests passed; the old smoke test alone failed because it still supplied the tool JDK directory, which v3 correctly rejects as missing a system library. |
| same named Failsafe selector after fixture correction | GREEN, coordinator; report re-read locally | `JdtSyntaxHelperRealIT`: 4 tests, 0 failures, 0 errors; Maven reported `BUILD SUCCESS` in 45.737 s. |
| selected `JdtProjectSettingsReadbackIT#catalogsAndCollectsAcrossModuleEdgeWithPerModuleTargetPlatforms` | GREEN, coordinator; report re-read locally | 1 test, 0 failures, 0 errors in 30.99 s; separate workspace integration evidence, not a claim that the formal technical CLI is connected. |
| final scoped source/doc/status audit and `git diff --check` | clean | Target archive-only implementation, fixture correction, durable documentation, and own progress record are present; no whitespace diagnostics. |

## Decisions

- Keep the method package-private, return a canonical singleton archive path, and leave Step03 navigation unchanged.
- Do not add a host-JDK fallback, directory platform entry, JDK resolver, or Maven behavior.

## Blockers

- No blocker for this scoped archive-wiring change. The selected workspace bridge case passed, but formal CLI completion, comprehensive readiness, and the next Vue work remain outside this task.

## Exact next action

- Hand off the verified narrow result. Start no new implementation or heavy build in this work unit.

## Resume checks

- Re-read this progress record, check shared status, inspect the named real-helper test, and coordinate Maven before running it.

## Plan closeout destinations

- Durable decisions: `docs/modules/java-code-engines/jdt-engine.md` and `docs/modules/technical-analysis/java-readiness.md`
- Remaining issues: `docs/supplements/implementation-lessons-and-followups.md`
- Verification and output references: `progress/technical-external-handoff-coordination.md`
