# Progress: ProgramGraphs shared syntax failure boundary test

- Status: COMPLETE
- Agent role: direct Step03 test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: focused `ProgramGraphsExecution` tests proving shared JDT/tool protocol, configuration, source, and index failures do not become per-entry `NOT_COLLECTED` outputs followed by successful index publication, while `JDT_QUERY_FAILED` remains entry-local. Test-only; no production code or broad suite.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, TDD guidance, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read the current `ProgramGraphsExecution`, selected-entry execution tests, and their in-memory session fixture.
- Reconfirmed the existing collector-level test retains a returned `UNRESOLVED_CALL` as a local limitation; this task separates shared tool failures from the explicitly entry-local `JDT_QUERY_FAILED` policy.
- Added a parameterized public-seam test for `JDT_PROTOCOL_INVALID`, `ENGINE_CONFIGURATION_INVALID`, `SOURCE_INVALID`, `JDT_INDEX_FAILED`, `JDT_SYNTAX_PROTOCOL_INVALID`, and `JDT_SYNTAX_PROCESS_FAILED`. It supplies a valid catalog and throws during collection, requiring each typed shared failure to escape before remaining entries can be marked `NOT_COLLECTED` and published.
- Added a separate `JDT_QUERY_FAILED` test requiring successful publication with each affected entry preserved as `NOT_COLLECTED` and the query failure code retained in its local reason.
- Parent approved the narrow public-fixture consistency repair: its source payload schemas are v2, so the source inventory fixture module version is now v2 as required by the existing production validator.

## Current state

- Terra has implemented propagation for the original syntax-helper failures. The expanded fatal-code test now covers the four additional shared-failure classes, and the local query-failure test protects existing entry-local behavior.
- The targeted selector confirms the additional four shared-failure classes are still downgraded to local entry failures, while both syntax-helper failure codes propagate. The local query-failure case passes and confirms `JDT_QUERY_FAILED` remains entry-local.

## Changed files

- `progress/technical-program-graphs-syntax-failure-test.md`
- `src/test/java/org/sourceanalysis/app/analysis/graph/ProgramGraphsSelectedEntryExecutionTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/graph/ProgramGraphsPublicFixture.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Preserve broad pre-existing shared-worktree changes. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/analysis/graph/ProgramGraphsSelectedEntryExecutionTest.java progress/technical-program-graphs-syntax-failure-test.md` | passed | No whitespace errors. |
| Targeted ProgramGraphs test selector (first attempt) | setup error, not a valid RED | Both parameterized invocations failed before execution with `MODULE_INSTALL_REQUEST_INVALID` because the fixture module said v1 while payload schemas were v2. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs '-Dtest=ProgramGraphsSelectedEntryExecutionTest#abortsIndexPublicationWhenSharedSyntaxHelperFails' test` | expected RED, exit 1 | 2 parameterized invocations, both failed at `Expecting code to raise a throwable.` Logs confirmed both discovered entries were marked failed, collection completed, and index publication completed. Maven total time: 25.643 seconds. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=ProgramGraphsSelectedEntryExecutionTest test` | expected partial RED, exit 1 | 9 tests, 4 failures, 0 errors; `JDT_PROTOCOL_INVALID`, `ENGINE_CONFIGURATION_INVALID`, `SOURCE_INVALID`, and `JDT_INDEX_FAILED` fail at `Expecting code to raise a throwable.` The syntax protocol/process cases pass, as do the local `JDT_QUERY_FAILED` test and two existing selected-entry tests. Maven total time: 32.057 seconds. |

## Decisions

- Inject only a deterministic `JavaCodeSession` double at the existing public `ProgramGraphsExecution` seam; retain the real predecessor publications and index publisher fixture.
- Keep `JDT_QUERY_FAILED` and returned limitations such as `UNRESOLVED_CALL` entry-local; shared protocol/configuration/source/index failures must abort index publication.

## Blockers

- None; the targeted selector completed and released the Maven slot.

## Exact next action

- Hand the four remaining fatal-code RED cases to Terra; keep `JDT_QUERY_FAILED` entry-local. Do not modify production or run a broader suite.

## Resume checks

- Re-read this progress record and inspect Git status before editing shared tests.
- Do not alter production code, launch JDT/customer tools, overlap another test process, or run a broad suite.

## Plan closeout destinations

- Durable decisions: technical-analysis Step03 design and JDT engine contract.
- Remaining implementation: Terra owns production classification; the expanded direct selector verifies it.
- Verification and output references: this progress record and parent-task handoff.
