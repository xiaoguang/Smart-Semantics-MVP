# Progress: Technical C2 request/output/registry RED tests

- Status: IN_PROGRESS
- Agent role: Test owner; RED tests only, no production changes
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: C2 request v4, output v8, and strict legacy request/output reads through the real filesystem registry; currently awaiting approval of the next C3 test design only
- Owning plan: `docs/plans/technical-analysis-cli-and-vue-cleanup-design.md`, C2
- Approved inputs: Self-owned temporary registry fixtures and new direct tests only; no customer build/model execution
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared source-code checkout

## Completed

- Read `docs/modules/technical-analysis/cli-and-runtime.md` sections 3, 4, and 6 and inspected the current request, output, execution-intent, registry, and adjacent registry tests.
- Recorded the pre-existing dirty worktree before C2 edits; this progress file is the first C2-owned addition.

## Current state

- Root and Terra froze the request v4 branch: `RequestKind.TECHNICAL_ANALYSIS`, `TechnicalAnalysisInputs`, `TechnicalOperation`, the outer selected basis, and the operation-to-upstream-step mapping.
- Request test RED was established, then Terra's request-only implementation passed its targeted selector (5 tests, 0 failures/errors/skips); I did not change production files.
- Added a separate v8 test class for a real FAILED R1 registry roundtrip with only R1-owned module 5/6 reports, derived-output-list tamper rejection, and a strict historical v7 read that has no technical output.
- Added a full R3 roundtrip that preserves the R0 source basis, R1 Step02/03, R2 Step04, and current R3 Step05 owner chain; added explicit historical v3-v7 output roundtrips that must not acquire a technical branch.
- The frozen v8 output shape is `TechnicalRunOutput`; its derived output list is checked in fixed order and tampering with that wire list must fail reopen.
- Root identified that COLLECT_CODE `READY` and `READY_WITH_LIMITATIONS` both require module 5 readiness and module 6 frontend publications, while BLOCKED may expose only reports actually installed. The direct v8 boundary test now asserts omission of either module report is rejected under both continuable statuses, while a BLOCKED report-only result remains valid. Its focused RED is established: Surefire 1 test, 1 failure, 0 errors/skips. `TechnicalRunOutput` accepted `COLLECT_CODE + READY` with Step02/Step03 and module 6 present but module 5 absent; other loop cases were not reached after that first failure. Terra owns the GREEN rerun and the slot is released.
- Terra reports the request selector GREEN (5 tests, 0 failures/errors/skips); that run predated my added historical v2/v3 null-branch characterization, which is not yet verified.
- The v8 selector was run after the request selector's Maven slot was released and produced the expected missing-API RED; I immediately released the slot back to Terra.
- Root asked for the C3 Maven edge/scope and pre-action limit test design before any C3 RED changes; I sent a minimal fixture proposal and open semantic questions. No C3 test or production files have been edited and Maven remains idle.

## Changed files

- `progress/technical-c2-request-output-registry-tests.md`
- `src/test/java/org/sourceanalysis/app/runtime/TechnicalAnalysisRunRequestV4Test.java`
- `src/test/java/org/sourceanalysis/app/runtime/TechnicalAnalysisRunOutputV8Test.java`
- No C3 files added pending parent design approval.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short --branch` | completed before C2 edits | Shared worktree already contains extensive unrelated changes; preserved them. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisRunRequestV4Test test` | expected RED before request implementation | Reached test compilation and failed with 15 missing-symbol errors for the frozen request v4 API; no test method ran. |
| Same request selector, Terra's implementation run | passed | Terra verified Surefire XML: 5 tests, 0 failures, 0 errors, 0 skipped. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisRunOutputV8Test test` | expected RED before output implementation | Reached test compilation and failed with 23 missing-symbol errors for the frozen v8 output API (`TechnicalRunOutput`, both technical status enums, and `AnalysisRunOutput.technicalOutput()`); no test method ran. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs '-Dtest=TechnicalAnalysisRunOutputV8Test#continuableR1RequiresBothReportsButBlockedMayExposeOnlyInstalledReports' test` | RED, exit 1 | Surefire: 1 test, 1 failure, 0 errors/skips. R1 READY accepted missing module 5 readiness although Step02/Step03 and module 6 were present. |
| `git diff --no-index --check /dev/null <each owned C2 test/progress file>` | passed | No whitespace errors in the untracked owned files. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/runtime/TechnicalAnalysisRunOutputV8Test.java` | passed | No whitespace errors in the new COLLECT_CODE readiness/frontend boundary test. |

## Decisions

- Do not invent API names or field shapes; align tests to the production owner's confirmed internal contract.
- Do not run any Maven command until the sole build slot is confirmed free; when approved, run only the added selector with the isolated cache and configured Java 17 toolchain.
- Do not modify or normalize historical fixtures outside the exact assertions needed by the new tests.
- Request wire key is frozen as `technicalAnalysisInputs`; operation-to-step mapping is COLLECT_CODE→VERIFIED_SOURCE_INVENTORY, ANALYZE_PERSISTENCE→PROGRAM_GRAPHS, ASSEMBLE_MATERIALS→PROVEN_CODE_FACTS.

## Blockers

- The COLLECT_CODE completeness boundary RED is established; Terra owns the focused GREEN rerun.

## Exact next action

- Wait for Terra's focused GREEN rerun of the COLLECT_CODE boundary method. Continue the separately tracked technical-config intent admission tests in `progress/technical-entry-admission-tests.md` only after the serialized Maven slot is available.

## Resume checks

- Recheck `git status --short` immediately before each edit; keep ownership to the new C2 test/progress files.
- Confirm no other agent is running Maven before testing.

## Plan closeout destinations

- Durable decisions: update the owning technical-analysis contract/docs when the implementation owner lands the agreed schema.
- Remaining issues: this handoff while the C2 test task is active.
- Verification and output references: append exact new-selector command and RED output here.
