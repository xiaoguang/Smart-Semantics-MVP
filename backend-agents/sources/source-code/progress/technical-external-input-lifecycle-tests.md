# Progress: external compilation-input lifecycle tests

- Status: COMPLETE
- Agent role: direct lifecycle test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: one queued technical collect-code run mutated before execution; verify the saved `JAVA_COMPILATION_INPUT_CHANGED` blocker and no JDT/Provider activity. No production edits, customer Maven/JDT/model execution, or full suite.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, current dependency-preparation contract, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read the full source-code `AGENTS.md`, active dependency-preparation contract, and applicable test-driven-development guidance.
- Recorded the broad dirty worktree and preserved existing changes.
- Confirmed the runtime queues a request identity from the external JSON/effective classpath/JAR/JDK basis and rechecks that basis in `executeCollectCodeRun` before readiness preparation.
- Replaced the obsolete Maven-profile request-selection case with one direct Agent lifecycle regression. It queues a valid external input, mutates its JSON, JAR bytes, and target-JDK release metadata, then executes the same run.
- Verified the persisted run ends FAILED with BLOCKED module-5 readiness naming `JAVA_COMPILATION_INPUT_CHANGED`; the JDT launch marker and application-discovery/navigation outputs remain absent.

## Current state

- The test uses `LocalRepositoryAnalysisAgent` with the configured coordinator seam so mutation occurs after queueing and reaches the execution-time identity guard; named CLI `--run` admission would reject the changed request earlier.
- Existing production guard was already implemented. This work adds regression coverage and no production behavior.

## Changed files

- `progress/technical-external-input-lifecycle-tests.md`
- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Formal checkout contains broad pre-existing tracked and untracked work; edits remain scoped. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedExternalCompilationInputPersistsBlockBeforeTools test` | pass (run by parent) | 1 test, 0 failures, 0 errors; BUILD SUCCESS. |

## Decisions

- Keep one regression covering raw input JSON, JAR bytes, and target JDK `release` metadata mutations.
- Assert the failed Agent run has a persisted technical output/readiness publication with the named blocker and no JDT launch marker or analysis outputs.
- Broader obsolete `AUTO_MAVEN` fixture migration remains separate work.

## Blockers

- None for this lifecycle test task.

## Exact next action

- Handed off the exact selector and its pass result to the parent; do not run another Maven command in this task.

## Resume checks

- Recheck `git status --short` and inspect only overlapping files before edits.
- Do not run the captured customer Maven/JDT/model or a full suite.

## Plan closeout destinations

- Durable decisions: technical-analysis dependency-preparation contract.
- Remaining issues: broader obsolete `AUTO_MAVEN` fixture migration is separate work.
- Verification and output references: parent-task handoff and this progress record.
