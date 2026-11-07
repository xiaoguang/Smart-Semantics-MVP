# Progress: R1 fake toolchain identity fixture tests

- Status: IN_PROGRESS
- Agent role: direct test-fixture author for the R1 READY fake-session selectors
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: keep the empty-catalog READY R1 lifecycle fixture aligned with configured-request hashing and Spring MVC profile admission. No production changes and no real tool execution.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: the existing prepared R0, valid external compilation input, explicit fake session opener, and test-only inert identity files.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared dirty source-code checkout; preserve all unrelated work.

## Completed

- Reviewed both direct R1 fake-session tests and the production admission behavior: configured request identity reads all regular files under `jdtInstallation`, plus `toolJavaHome/release` and `toolJavaHome/bin/java`; READY JDT opening remains behind the injected session opener.
- The nonempty Controller→Service selector already creates both readable fake identity paths. The empty-index selector was missing the paths and still asserted that the configured JDT directory did not exist.
- Added `writeFakeToolchainIdentityFixture(...)` and wired its inert JDT/tool-Java identities into the empty-index READY R1 test; the test checks those identity bytes remain unchanged after execution.
- Updated the runtime acceptance doc to state these are content-readable identity inputs only and the test session opener remains the only session provider.
- After the first selector run exposed the fixture's lack of Spring MVC profile evidence, added a `spring-webmvc` dependency signal only to this selector's POM. The shared `writeReadySource(...)` helper remains unchanged, and the source remains a plain class with no HTTP handler.
- Added a reopened Step02 assertion that the saved `entry-points.jsonl` is blank, preserving the empty-catalog/no-route contract.

## Current state

- Fixture and documentation edits are complete. No production code was touched.
- The coordinated rerun completed after the POM adjustment. It still fails the outer execution exit-code assertion with `TECHNICAL_CONFIGURATION_INVALID`; root owns diagnosis of this next failure. The Maven slot has been returned.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-r1-toolchain-fixture-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Shared dirty tree preserved. |
| scoped documentation `git diff --check` | passed | No whitespace diagnostics in `cli-and-runtime.md`; untracked source/progress no-index checks also emitted no whitespace diagnostics. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsR1FrontendAndStep02Step03ThroughTheAgent test` | 1 test, 1 failure, 0 errors; Maven 28.367 s (before the Spring MVC fixture correction) | Test compilation passed for 186 test sources. Runtime returned `SOURCE_ANALYSIS_FAILED:TECHNICAL_CONFIGURATION_INVALID`; first assertion failure was exit code at line 1790, so saved-output checks were not reached. Root's later trace isolated the missing Spring MVC profile signal; rerun pending coordination. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsR1FrontendAndStep02Step03ThroughTheAgent test` | 1 test, 1 failure, 0 errors; test 2.515 s, Maven 01:06 | Test compilation passed for 186 test sources. After adding the selector-local `spring-webmvc` signal, runtime still returned `SOURCE_ANALYSIS_FAILED:TECHNICAL_CONFIGURATION_INVALID`; first failure is the exit-code assertion at line 1808. Step02 blank-entry and saved-output assertions were not reached. Slot returned to root. |

## Decisions

- Provide ordinary readable files only; never execute the fake JDT or tool-Java content.
- Keep production path/content admission unchanged. The injected `JavaCodeSession` opener is the only session used by these tests.
- Leave the nonempty selector's identity writes intact because it already creates `jdtInstallation/bin/jdtls` and both `toolJavaHome/release` and `toolJavaHome/bin/java`.

## Blockers

- The updated selector ran once, but remains failing with `TECHNICAL_CONFIGURATION_INVALID`; do not rerun without root coordination.

## Exact next action

- Await root's diagnosis/direction for `TECHNICAL_CONFIGURATION_INVALID`; do not broaden or rerun the selector without coordination.

## Resume checks

- Recheck root/Terra build-slot status before Maven.
- Do not modify production code or weaken missing-path admission.

## Plan closeout destinations

- Durable fixture and acceptance wording: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining implementation: Terra/root own R1 runtime wiring.
- Verification and handoff: this progress record and the named selector output.
