# Progress: technical frontend tool-failure green

- Status: COMPLETE
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Preserve a frontend syntax-tool runtime failure's existing typed code and return exit 4 after R1 module 5 and Step02 have installed. Do not broaden error classification, recovery, JDT, Node, or discovery behavior.
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md
- Approved inputs: Luna's behavioral RED `TechnicalAnalysisSourceAdmissionTest#readyCollectCodePreservesStep02WhenFrontendToolRuntimeFails` (1 failure, 0 errors; actual generic configuration exit 2 rather than frontend tool exit 4), and root's approved bounded design.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` / formal source-code checkout

## Completed

- Read the runtime's existing outer failure boundary, `readyCollectCodeOutput` ordering, the supplied direct test, and the typed `FrontendHttpDiscoveryException` source.
- Confirmed module 5 and technical Step02 are installed before the enabled frontend syntax tool is obtained or discovery is invoked.
- Added the existing typed exception as the narrow failure boundary before the generic runtime translation. It preserves the frontend tool code and returns exit 4 without changing discovery, JDT, Node, or persisted-output mechanics.
- Corrected the supplied test's stale Step03 expectation after tracing the actual R1 ordering: a frontend tool failure is raised before Step03 begins, so its test session has no collected seeds. The test separately asserts the already-installed module 5 and Step02 artifacts.
- Updated the runtime contract documentation to describe the implemented boundary and the verified ordering.

## Final state

- `TechnicalAnalysisConfiguredRuntime.executeInternal` catches `FrontendHttpDiscoveryException` immediately before the generic `RuntimeException` translation, writes the original typed code, flushes, and returns exit 4.
- The R1 operation remains FAILED after that failure. Module 5 and technical Step02 remain installed; module 6 is not published and Step03 does not begin.

## Changed files

- progress/technical-frontend-tool-failure-green.md
- src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java
- src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java
- docs/modules/technical-analysis/cli-and-runtime.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `TechnicalAnalysisSourceAdmissionTest#readyCollectCodePreservesStep02WhenFrontendToolRuntimeFails` (Luna) | RED | 1 test, 1 failure, 0 errors/skips; tool failure was flattened to `TECHNICAL_CONFIGURATION_INVALID` with exit 2. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=TechnicalAnalysisSourceAdmissionTest#readyCollectCodePreservesStep02WhenFrontendToolRuntimeFails test` | First post-patch result | 1 test, 1 failure, 0 errors/skips; the typed exit-4 boundary passed, then a stale expectation incorrectly required a Step03 collection after the frontend failure (46.088s total). |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=TechnicalAnalysisSourceAdmissionTest#readyCollectCodePreservesStep02WhenFrontendToolRuntimeFails test` | GREEN | 1 test, 0 failures, 0 errors, 0 skips; BUILD SUCCESS (3.310s test time, 37.270s total). |
| `git diff --check` | GREEN | No whitespace errors after the final progress and durable-doc updates. |

## Decisions

- The existing frontend discovery exception is the narrow typed boundary; unrelated runtime failures retain their existing generic configuration translation.
- `collectedSeeds` is a Step03 probe, not proof that Step02 installed. At the frontend-tool boundary it must be empty because the approved order is module 5 → Step02 → frontend module 6 → Step03.

## Blockers

- None.

## Exact next action

- Await a separately supplied RED before broadening tool-failure classification or changing any other runtime path.

## Resume checks

- Re-read this file, `TechnicalAnalysisConfiguredRuntime.executeInternal`, and the direct test before touching this boundary again.

## Plan closeout destinations

- Durable decisions: docs/modules/technical-analysis/cli-and-runtime.md
- Remaining issues: other tool-failure categories require their own direct RED; this slice preserves only existing `FrontendHttpDiscoveryException` handling. The fixed-source frontend acceptance remains outside this fixture-level selector.
- Verification and output references: one named selector; no customer Maven/JDT/Node/model execution.
