# Progress: technical R1 toolchain identity tests

- Status: IN_PROGRESS
- Agent role: direct R1 request-identity test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: add narrow direct tests proving that queued collect-code request identity changes when JDT installation launcher bytes or distinct tool-Java installation bytes change, and that an old QUEUED run is refused before the Java session opener. A separate release-only assertion checks the tool JDK release digest.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: parent-frozen two-selector contract; test-owned ordinary files only; unchanged external compilation-input file; package-private configured-runtime session-opener seam; real Agent/run-store fixture.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout; preserve shared dirty worktree changes.

## Completed

- Added the named JDT launcher-content identity selector to `TechnicalAnalysisSourceAdmissionTest`. It keeps the external compilation-input file unchanged, mutates only an inert test-owned launcher text file, and checks request identity, pre-opener rejection, and queued-state preservation together.
- Updated the technical runtime acceptance contract to include queued-run invalidation on JDT launcher byte changes.
- Ran the named selector and obtained a genuine RED: current `toolchainRef` does not change; execution reaches and opens the injected session; it returns `TECHNICAL_EXECUTION_NOT_CONNECTED`, mutates the run store, and leaves the run FAILED rather than QUEUED.
- Added a second selector for the distinct tool JDK. It separately verifies a release-only identity change, restores the release, then changes only inert `toolJavaHome/bin/java` bytes and asserts the same pre-opener invalidation behavior.
- The tool-Java selector also ran as RED: release-only identity is covered, but changing launcher bytes alone leaves `toolchainRef` unchanged and execution reaches the injected opener.

## Current state

- The JDT launcher selector has since passed under Terra's targeted run. The tool-Java selector is the current behavioral RED against the real configured runtime and run store. No production code changed here.
- Terra subsequently ran the named tool-Java selector GREEN (1/1); the regression requires both the tool-JDK release and launcher byte identity.
- Test source compilation also succeeded with the separate nonempty R1 Controller→Service selector present. Its own targeted behavioral run is deferred until root releases the shared slot.
- No customer JDT, Maven, or model/provider execution was in scope; only targeted offline project selectors were run.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-r1-toolchain-identity-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected earlier in this task | Shared checkout is broadly dirty; changes preserved. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java` | passed before docs/progress update | No whitespace errors. |
| `TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedJdtInstallationLauncherIsRejectedBeforeSessionOpener` (Terra targeted GREEN) | 1 test passed | Parent confirmed the formerly RED launcher-content selector now passes. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedToolJavaLauncherIsRejectedBeforeSessionOpener test` | RED; 1 test, 1 failure, 0 errors; 27.391 s Maven total | Release-only ref change assertion passes. With release restored, tool Java launcher bytes leave `toolchainRef` unchanged; opener is called, execution is `TECHNICAL_EXECUTION_NOT_CONNECTED`, store changes, and lifecycle becomes FAILED. External compilation-input hash stayed unchanged. |
| `TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedToolJavaLauncherIsRejectedBeforeSessionOpener` (Terra targeted GREEN) | 1 test passed | Parent confirmed tool-JDK release and launcher byte identity now pass. |

## Decisions

- The JDT identity selector mutates an ordinary launcher file under the same configured JDT installation path. The tool-JDK selector checks release identity separately and then mutates only the independent `toolJavaHome/bin/java` file. Both keep external `compilationInput` bytes fixed for the explicit old-run attempt.
- The new request must differ in `toolchainRef`; execution of the old explicit `--run` must emit `TECHNICAL_ARGUMENTS_INVALID`, keep lifecycle QUEUED, and never invoke the test session opener.
- All fake launchers are plain test text and are never executed.

## Blockers

- Identity selectors are GREEN. Root has the shared Maven slot; the separate nonempty R1 selector has been run once and its connection RED is recorded in `technical-r1-nonempty-navigation-tests.md`.

## Exact next action

- Identity work is done. Keep this record through whole-plan closeout, and use the separate R1 nonempty progress file for the remaining selector handoff.

## Resume checks

- Re-read this record and inspect the shared worktree before edits or builds.
- Preserve unrelated existing changes and do not launch JDT, Maven on customer sources, or any model/provider.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining issues: formal runtime identity implementation belongs to root/Terra.
- Verification and output references: this progress record and parent handoff.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
