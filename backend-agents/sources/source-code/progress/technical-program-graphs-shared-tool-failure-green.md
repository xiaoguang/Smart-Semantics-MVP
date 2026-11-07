# Progress: technical-program-graphs-shared-tool-failure-green

- Status: COMPLETE
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Scope: Narrow ProgramGraphs publication boundary: abort the operation for explicit shared syntax-helper failures, while retaining per-entry handling for `JDT_QUERY_FAILED` and other non-shared failures. No navigation selection, persistence schema, R1 runtime, Maven input, or frontend work.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; shared dirty worktree preserved.

## RED contract

- Luna first recorded two syntax-helper RED cases, then expanded the same selector to 9 tests with four intended failures: `JDT_PROTOCOL_INVALID`, `ENGINE_CONFIGURATION_INVALID`, `SOURCE_INVALID`, and `JDT_INDEX_FAILED` were incorrectly saved as per-entry `NOT_COLLECTED` results and publication continued. The syntax cases and a `JDT_QUERY_FAILED` local-publication control were already GREEN.
- The test requires the exact shared-failure `CodeEngineException` code to escape after the first affected entry. It proves no blanket rule: `JDT_QUERY_FAILED` still records a local `NOT_COLLECTED` entry and allows the other entry and index publication to complete.

## Intended minimal change

- Added explicit `sharedToolFailure(CodeEngineException)` classification in `ProgramGraphsExecution`. It rethrows only `JDT_PROTOCOL_INVALID`, `JDT_INDEX_FAILED`, `ENGINE_CONFIGURATION_INVALID`, `SOURCE_INVALID`, `JDT_TOOL_UNAVAILABLE`, and the four `JDT_SYNTAX_*` codes. It never inspects exception messages.
- Preserved existing local-entry behavior for `JDT_QUERY_FAILED`; collection order, publication mechanics, persistence schema, and navigation selection are unchanged.

## Verification plan

- No further Maven work for this task. Await root review and the next independently supplied direct RED.

## Verification

| Command | Result | Evidence |
| --- | --- | --- |
| Luna's offline `ProgramGraphsSelectedEntryExecutionTest` RED | recorded by task owner | 9 tests, 4 intended failures for the configuration/protocol/index/source codes; syntax codes and query-local control already passed |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=ProgramGraphsSelectedEntryExecutionTest test` | passed | final expanded run: 9 tests, 0 failures, 0 errors, 0 skips; Surefire 7.669s, Maven 45.823s |
