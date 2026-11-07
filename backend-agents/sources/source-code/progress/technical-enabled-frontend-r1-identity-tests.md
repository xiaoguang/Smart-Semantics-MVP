# Progress: enabled frontend R1 request identity tests

- Status: ACTIVE
- Agent role: Luna/xhigh test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Add focused tests proving enabled frontend static roots/aliases/mappings participate in `technicalProfileRef`, Node/helper/lockfile content participates in `toolchainRef`, and the formal READY R1 Agent path publishes an enabled module6 request linked to a Step02-discovered entry while preserving its Step03 call. Keep helper/lock paths framework-fixed and private.
- Owning plan: `docs/plans/technical-analysis-cli-and-vue-cleanup-design.md`
- Approved inputs: Synthetic R0 and test-owned external compilation input/toolchain fixtures; a dynamic `vue.config.js` frozen as R0 source text; no customer source, Maven, npm, Node execution, or live model.
- Current branch/worktree: Shared `codex/technical-analysis-cli-vue-deps` source-code checkout.

## Completed

- Added an enabled READY R1 test using the existing prepared-R0 Controller→Service fake-session fixture, one admitted Vue page, and the package-private frontend syntax-tool supplier seam. It asserts exact `/orders/list` link identity against the entryId reopened from this run's Step02 output, retains the Step03 call edge, and verifies the saved module6 index after fresh reopen.
- Strengthened the disabled empty-catalog R1 test to assert module6 `DISABLED` and that the syntax-tool supplier is never requested.

## Current state

The static-frontend profile identity selector reached the intended RED: the configured request profile stayed byte-identical after the selected root changed. The corrected Node-byte selector passed after aligning its test-owned reflection helper with the five-argument request seam; Node bytes change `toolchainRef` while preserving `technicalProfileRef` and stale queued runs reject before tools. The earlier Node failure was not a valid RED because it assigned the Node digest to the wrong identity. The helper/lockfile selector reached compile-time RED before Terra's implementation, then passed 1/1 under Terra. The formal enabled-R1 selector and disabled zero-tool assertion are written against the approved lazy `Supplier<FrontendSyntaxTool>` seam. The targeted build reached the expected compile-time RED: the runtime currently has no overload accepting that supplier after the JDT opener. No test method ran and no fixture/setup behavior was exercised. Root also accepted a follow-up R2 test design: a real Agent-produced R1, disabled/empty analyzer result, exact cross-run ancestry, and pre/post proof of no JDT/Node in R2; the empty mapper fixture will not claim SQL discovery.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`
- `progress/technical-enabled-frontend-r1-identity-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check` | PASS | No whitespace errors. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedEnabledFrontendIdentityIsRejectedBeforeTools test` | SETUP ERROR | Test compile stopped before execution: checked `IOException` from snapshotting store state inside the assertion lambda; moved the snapshot outside the lambda. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedEnabledFrontendIdentityIsRejectedBeforeTools test` | EXPECTED RED | 1 test, 1 assertion failure, 0 errors/skips; root-change profile identity equals the original at line 2028. Maven total 24.075s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedEnabledNodeExecutableBytesIsRejectedBeforeTools test` | SETUP FAILURE | 1 test, 1 failure, 0 errors; private helper searched for a four-argument `collectCodeRequest`, while runtime now takes five arguments. No tool identity assertion ran. Maven total 34.627s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedEnabledNodeExecutableBytesIsRejectedBeforeTools test` | PASS | 1 test, 0 failures/errors/skips; Maven total 27.122s, test 3.373s. Corrected assertion verifies Node bytes change `toolchainRef` while `technicalProfileRef` stays equal, with queued-run rejection and no Node/config execution. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#frameworkHelperAndLockfileBytesChangeToolchainIdentityOnly test` | EXPECTED API RED | Test compilation reports 8 `cannot find symbol: FrontendToolIdentity` errors at lines 84, 2377–2406, and 3477; no test method ran. Maven total 21.512s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsEnabledFrontendLinkAndControllerServiceInStep03 test` | EXPECTED API RED | Test compilation has exactly 2 `no suitable method found for execute(..., Supplier<FrontendSyntaxTool>)` errors at lines 1803 and 2771; current overloads end at the Java session opener. No test method ran. Maven total 19.601s. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java` | PASS | No whitespace errors after adapting the helper to the current five-argument seam. |
| `git diff --check` | PENDING | Run after Terra adds the agreed seam and the same selector reaches its behavioral result. |

## Decisions

- Keep dynamic customer configuration opaque; this test does not assert a concrete runtime base URL. The active helper is `tools/frontend-syntax-helper/main.cjs`; `src/main.cjs` is only a wrapper, and the lockfile is the root `package-lock.json`.
- Node, actual `tools/frontend-syntax-helper/main.cjs`, and its package lock belong to `toolchainRef`, not `technicalProfileRef`; the thin `src/main.cjs` wrapper is not the helper algorithm identity.

## Blockers

- The formal enabled-R1 selector requires Terra's package-private execution overload that accepts a lazy `Supplier<FrontendSyntaxTool>`; no production code is changed by this test task. Build slot is released.

## Exact next action

Wait for Terra's enabled-R1 GREEN and a coordinated slot. Then rerun only `TechnicalAnalysisSourceAdmissionTest#readyCollectCodePersistsEnabledFrontendLinkAndControllerServiceInStep03`; after it passes, add the accepted R2 cross-run selector. Do not run a broad suite or a real frontend process.

## Resume checks

- Recheck shared `git status --short`; preserve unrelated changes.
- Confirm the selected fixture uses a test-owned synthetic R0 and never executes the fake tool scripts.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/cli-and-runtime.md`
- Remaining issues: root/Terra implementation of enabled frontend request identity/R1 execution; subsequent Step03 source-provenance test.
- Verification and output references: this progress file.
