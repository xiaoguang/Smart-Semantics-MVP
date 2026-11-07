# Progress: technical R2 cross-run persistence green

- Status: GREEN (targeted fixture); awaiting next assigned RED before further production edits
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Wire `analyze-persistence --code-run <R1>` through the existing Agent/store, reopen the exact R0/R1 ancestry, reuse the existing persistence analyzer, and publish/reopen technical Step04 v2 under R2. Preserve legacy v1 publish/read behavior and keep JDT, Node, customer tools, and R3 out of scope.
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md, C6
- Approved inputs: Luna's named behavioral RED `TechnicalAnalysisSourceAdmissionTest#analyzePersistence...` (1 failure, 0 errors/skips, 43.454s); no customer Maven/JDT/Node/model execution.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` / formal source-code checkout

## Completed

- Read root and scoped instructions plus the Step04 and technical runtime contracts.
- Confirmed Luna's supplied RED reached the Agent then returned `TECHNICAL_EXECUTION_NOT_CONNECTED` before persistence work.
- Added the narrow `analyze-persistence --code-run <R1>` Agent path. It reopens exact R0 through the source-preparation policy store and exact R1 through the technical policy store, then creates R2 without JDT or Node.
- Added Step04 technical v2 publication and strict reopen seams with separate R1/R2 controls. Legacy v1 same-run publisher/reader entry points remain intact.
- Added the required `PERSISTENCE_MATERIAL_INDEX` technical policy and aligned the test-owned derived policy fixture.
- Corrected `AnalysisRunOutput.technical` so persisted technical output retains the exact selected R0 source basis instead of discarding it.
- Updated the Step04 and technical-runtime durable contracts to distinguish targeted fixture verification from fixed-source and R3 work.

## Current state

- Targeted R2 fixture is GREEN. No R3 production change has been made.

## Changed files

- src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java
- src/main/java/org/sourceanalysis/app/analysis/graph/PersistedProgramGraphInputReader.java
- src/main/java/org/sourceanalysis/app/analysis/graph/ProgramGraphsExecution.java
- src/main/java/org/sourceanalysis/app/analysis/persistence/publish/PersistenceMaterialPublisher.java
- src/main/java/org/sourceanalysis/app/analysis/persistence/publish/PersistenceMaterialReader.java
- src/main/java/org/sourceanalysis/app/runtime/AnalysisRunOutput.java
- src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java (only the derived technical policy fixture)
- tools/repository-run/technical-analysis-artifact-policy-set-v1.json
- docs/analysis-steps/04-proven-code-facts.md
- docs/modules/technical-analysis/cli-and-runtime.md
- progress/technical-r2-green.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `TechnicalAnalysisSourceAdmissionTest#analyzePersistence...` (Luna) | RED | 1 failure, `TECHNICAL_EXECUTION_NOT_CONNECTED`, 43.454s |
| `mvn -o -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=TechnicalAnalysisSourceAdmissionTest#analyzePersistencePublishesR2Step04FromExactR1WithoutJdtOrNode test` | not run | stopped before compilation because Maven was not passed the required local JDK 17 toolchain |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=TechnicalAnalysisSourceAdmissionTest#analyzePersistencePublishesR2Step04FromExactR1WithoutJdtOrNode test` | GREEN | 1 test, 0 failures/errors/skips; 58.453s total. The earlier same command before the source-basis correction executed 1 test and exposed only `AnalysisRunOutput.selectedSourceBasis()==null`. |

## Decisions

- Use a technical v2 cross-run branch with explicit R0/R1/R2 provenance; do not weaken legacy same-run v1 guards.
- R0 uses only the configured source-preparation step store. R1/R2 use only the configured technical step store; the Step04 v2 reader separately validates both and never substitutes one policy registry for the other.

## Blockers

- No active blocker. R3 test/implementation is intentionally deferred to a new RED handoff.

## Known gaps / unverified boundaries

- `TechnicalAnalysisConfiguredRuntime.inspect` and `artifact` still reopen only the BLOCKED R1 observation path. R2 command publication and typed reopen are verified inside execution, but completed-R2 CLI query is not wired or directly tested yet.
- The GREEN fixture has an empty mapper catalog. It proves exact R0/R1/R2 ownership, strict cross-policy reopen, and zero JDT/Node, not fixed-source MyBatis XML/SQL output or full frontend-to-SQL acceptance.
- Forged-v2-receipt negatives and queued-R2 configuration-change rejection need their own direct RED tests before any additional behavior is claimed.

## Exact next action

- Wait for root's next RED handoff; do not begin R3 or broaden R2 verification without a new scoped authorization.

## Resume checks

- Re-read this file, `git status --short`, and the newly assigned direct selector before further edits.

## Plan closeout destinations

- Durable decisions: docs/modules/technical-analysis/cli-and-runtime.md and docs/analysis-steps/04-proven-code-facts.md
- Remaining issues: C7/R3 and fixed-source acceptance
- Verification and output references: named R2 selector only
