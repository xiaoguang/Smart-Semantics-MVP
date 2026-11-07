# Progress: technical R1 nonempty navigation test

- Status: IN_PROGRESS
- Agent role: direct R1 navigation test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: prove that a single saved Spring MVC Controller entry from Step02 is passed to an injected Java session and that the Controller→Service call is persisted and independently reopened in Step03.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: a synthetic prepared R0, valid external compilation input, frontend disabled, and an in-memory Java session; no real JDT, Node, customer Maven, or model/provider execution.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared dirty source-code checkout; unrelated changes preserved.

## Completed

- Added `TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsControllerServiceEntryAndCallInStep03`.
- The fixture adds a synthetic Spring MVC Controller route and Service method to one test-owned source file, provides a typed Java catalog, and returns one typed call linking the controller method to the service method.
- The assertions reopen Step02 `entry-points.jsonl` and the typed Step03 Java index, requiring the same entry method and a collected call target.
- The fake JDT launcher and tool-Java launcher are ordinary text files; frontend discovery is disabled.

## Current state

- Maven test compilation completed successfully while the tool-Java identity selector ran.
- The selector was executed once after root released the slot. It reached the formal runtime and failed at the expected not-connected boundary (`TECHNICAL_EXECUTION_NOT_CONNECTED`) before any Step02/Step03 reopen assertions; root and Terra have the exact result.
- No additional selector or broad build was run.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-r1-nonempty-navigation-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Tool-Java identity selector's Maven `testCompile` phase | passed | All 186 test sources compiled, including this fixture; its own JUnit method was not selected. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsControllerServiceEntryAndCallInStep03 test` | RED; 1 test, 1 failure, 0 errors; 4.692 s Maven total | Test line 1993: `exitCode.isZero()` failed because the runtime returned `SOURCE_ANALYSIS_FAILED:TECHNICAL_EXECUTION_NOT_CONNECTED`; no Step02/03 assertions ran. |
| scoped `git diff --check` | passed after contract update | No whitespace diagnostics in the durable doc or test file. |

## Decisions

- Keep this as a single lifecycle contract test, not a new navigation implementation or a real Java compiler test.
- Assert the persisted/reopened Step02 and Step03 relationship; do not infer success from exit code or a nonempty artifact directory.

## Blockers

- Wait for Terra's first R1 implementation GREEN and root's next scoped test instruction; the initial R1 connection RED has been reported.

## Exact next action

- Keep the test focused as R1 implementation proceeds. Do not rerun or expand the selector without root's direction.

## Plan closeout destinations

- Durable contract: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining production issues: root/Terra owns R1 runtime implementation; this test must not modify it.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
