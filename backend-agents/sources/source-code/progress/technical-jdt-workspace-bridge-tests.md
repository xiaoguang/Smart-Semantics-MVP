# Progress: JDT workspace bridge tests

- Status: TESTS PREPARED; FIXTURE-ADJUSTED RETRY INCONCLUSIVE (handed back to root)
- Agent role: Focused RED test author
- Model: GPT-6 Luna / xhigh (assigned test-writing role)
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Stage 2 JDT multi-module session bridge tests; one specifically authorized external-input fixture correction
- Owning plan: `docs/plans/technical-analysis-cli-and-vue-cleanup-design.md`, C2
- Approved inputs: `docs/modules/technical-analysis/README.md`, `java-readiness.md`, `dependency-preparation.md`, existing JDT tests and self-owned fixtures
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; shared worktree is already dirty and will be preserved

## Completed

- Read applicable repository instructions, the Stage 2 design, and existing JDT/test fixtures.
- Confirmed `JdtWorkspaceSession.catalog()` and `collect()` currently throw `syntaxEnvironmentRequired()` and the language-server client has no per-module helper opening path.
- Corrected the two root-identified external-input fixture issues in `JavaCompilationInputReaderTest`.

## Current state

- Added a named, self-owned two-module real-JDT IT covering one LS workspace, distinct per-module target VM readback, Java 8 vs Java 17 Core target-platform diagnostics, merged source ownership/catalog, web-to-common collection over an explicit project edge, exact entry key/range routing, and refusal of missing/mismatched entry seeds.
- Added a direct duplicate-source-owner binding test; no production code was changed.
- Root explicitly authorized two corrections to `JavaCompilationInputReaderTest` fixtures; no production files are in scope.
- Root released the exclusive Maven slot after Terra's final Stage 1 build completed. The first named bridge selector compiled and ran, but failed before the expected catalog boundary during workspace settings readback. Root identified the common fixture's Java 8-incompatible `Optional.isEmpty()` as a possible startup trigger, authorized replacing it with `isPresent()`, and requested exactly one rerun. The adjusted retry failed at the same readback timeout; root now owns further diagnosis. No additional tests or builds were run.

## Changed files

- `progress/technical-jdt-workspace-bridge-tests.md` (this handoff)
- `src/test/java/org/sourceanalysis/app/analysis/code/JavaCompilationInputReaderTest.java` (authorized fixture-only corrections)
- `src/test/java/org/sourceanalysis/app/analysis/code/jdt/JdtProjectSettingsReadbackIT.java` (appended only; existing tests/assertions remain unchanged)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Read before edits | Pre-existing shared changes recorded; preserved |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -P real-jdt-it -DskipUTs=true -DskipITs=false '-Dit.test=JdtProjectSettingsReadbackIT#catalogsAndCollectsAcrossModuleEdgeWithPerModuleTargetPlatforms' -Dsourceanalysis.jdt.testDistribution=/private/tmp/jdt-readback-debug.SXzQQC/distribution -Dsourceanalysis.jdt.testJavaHome=/Library/Java/JavaVirtualMachines/jdk-26.jdk/Contents/Home -Dsourceanalysis.jdt.testTargetJavaHome=/Library/Java/JavaVirtualMachines/jdk1.8.0_181.jdk/Contents/Home -Dsourceanalysis.jdt.testSecondTargetJavaHome=/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home verify` | INCONCLUSIVE | Main/test compilation succeeded; Surefire skipped; Failsafe selected exactly 1 test (0 failures, 1 error, 0 skipped). It timed out in `JdtWorkspaceSession.open` at `readProjectSettings` (`JdtWorkspaceSession.java:82`, test line 247): `JDT_QUERY_FAILED: JDT could not read the JDT project settings`; shutdown also timed out as a suppressed error. It did not reach `catalog()` or assert `syntaxEnvironmentRequired`. Report: `target/failsafe-reports/org.sourceanalysis.app.analysis.code.jdt.JdtProjectSettingsReadbackIT.txt`. Root requested no retries or other builds. |
| Same selector, after changing common's source probe from Java-11-only `Optional.isEmpty()` to Java-8-valid `Optional.isPresent()` and removing the common-side expected API error | INCONCLUSIVE | Compilation succeeded; Surefire skipped; Failsafe again selected exactly 1 test (0 failures, 1 error, 0 skipped; 66.68s). Same `JDT_QUERY_FAILED: JDT could not read the JDT project settings` timeout at `JdtWorkspaceSession.open` / `readProjectSettings` (`JdtWorkspaceSession.java:82`, test line 247), with shutdown timeout suppressed. Still did not reach `catalog()`. Report: `target/failsafe-reports/org.sourceanalysis.app.analysis.code.jdt.JdtProjectSettingsReadbackIT.txt`. No more retries authorized or run. |

## Decisions

- Use self-owned, two-module fixture sources only; no customer source, Maven downloads, or model calls.
- Treat `docs/modules/technical-analysis/` contracts as consistent with the approved Stage 2 plan; update durable design only if tests uncover a contract conflict.

## Blockers

- Neither named run reached the contract RED: workspace settings readback timed out before `catalog()` even after replacing the common Java-8-incompatible probe. Root owns diagnosis. No more retry or other JDT test is in scope.

## Exact next action

Hand off both exact inconclusive results to root. Do not rerun or broaden testing.

## Resume checks

- Re-read this file and run `git status --short` before further edits.
- Preserve all pre-existing changes in the shared checkout.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/java-readiness.md` if a test exposes a contract conflict.
- Remaining issues: owning Stage 2 plan and root handoff.
- Verification and output references: `target/failsafe-reports/org.sourceanalysis.app.analysis.code.jdt.JdtProjectSettingsReadbackIT.txt` (latest retry; first run was overwritten by Failsafe).
