# Progress: frontend index disabled-status persistence test

- Status: IN_PROGRESS
- Agent role: direct module-6 test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: add one direct canonical-store RED proving `DISABLED` empty frontend indices remain distinguishable from `ENABLED` zero-request indices after module-6 publication and fresh reopen. No production changes or real JDT/Node/customer tooling.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: synthetic prepared R0, test-owned run registry/module store, and the frozen typed `FrontendHttpIndex` status contract.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared dirty source-code checkout; unrelated work preserved.

## Completed

- Added `TechnicalArtifactQueryAgentTest#frontendHttpIndexModuleSixPersistsDisabledStatusDistinctFromEnabledEmpty`.
- The selector uses the four-list constructor as an `ENABLED` empty control, publishes `FrontendHttpIndex.disabledIndex()` to canonical module 6, checks the HEADER status, and requires fresh typed reopen to preserve `DISABLED`.
- Updated `docs/modules/technical-analysis/frontend-http-discovery.md` to define the status distinction and persisted HEADER/reopen contract.

## Current state

- Production `FrontendHttpIndex` and module publisher do not yet expose/persist status; the direct test is expected to be compile-time RED until Terra implements the contract.
- The exact selector ran once after the slot notice. Maven exited 1 during production compilation, before test compilation or JUnit execution, because `TechnicalAnalysisConfiguredRuntime.java:201` references missing `Configuration.openJdtSession(JavaCompilationEnvironment)`. This is not a status-contract RED and no assertion ran.
- Corrected the unrelated legacy same-run graph regression naming and documentation so it is not misrepresented as the R1 cross-run test.

## Changed files

- `src/test/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryAgentTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/graph/ProgramGraphsSelectedEntryExecutionTest.java`
- `docs/modules/technical-analysis/frontend-http-discovery.md`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-frontend-index-status-tests.md`
- `progress/technical-r1-forged-controls-test.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `rg` search across graph tests | inspected | Existing tests cover persisted payload/upstream tampering; no direct caller-supplied same-run control mismatch test was found. |
| `git diff --check` | pending | Run scoped after edits. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalArtifactQueryAgentTest#frontendHttpIndexModuleSixPersistsDisabledStatusDistinctFromEnabledEmpty test` | blocked before tests, exit 1; 14.829 s wall / 12.027 s Maven | Main-source compile failed at `TechnicalAnalysisConfiguredRuntime.java:201`: unresolved `Configuration.openJdtSession(JavaCompilationEnvironment)` method reference. No test method ran. |

## Decisions

- Four-list `FrontendHttpIndex` construction remains `ENABLED`, even with no records; `disabledIndex()` is explicit.
- Module-6 HEADER persists status, and `reopen` must return the same typed status rather than infer status from request count.
- The legacy control-mismatch regression is preserved under an explicit same-run name; it proves nothing about the future technical v3 R1 cross-run guard.

## Blockers

- Waiting for Terra/root to resolve the shared production compile error and coordinate one rerun of the same selector.

## Exact next action

- After the shared compile error is resolved and root releases the slot, rerun only the named selector to capture the actual status-contract RED.

## Resume checks

- Check Git status and root's build-slot message before any Maven command.
- Preserve shared dirty work and do not touch production implementation.

## Plan closeout destinations

- Durable status contract: `docs/modules/technical-analysis/frontend-http-discovery.md`.
- Remaining implementation: Terra owns the typed index and publisher status change.
- Verification and output references: this progress record and the direct selector result.
