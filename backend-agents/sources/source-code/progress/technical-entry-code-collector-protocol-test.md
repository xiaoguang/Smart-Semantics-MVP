# Progress: EntryCodeCollector helper failure boundary test

- Status: COMPLETE
- Agent role: direct Step02 test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: one focused `EntryCodeCollectorTest` RED proving JDT syntax-helper protocol/process failures fail `catalog()` instead of becoming per-file `SYNTAX_UNAVAILABLE`, with a companion assertion that ordinary returned source syntax diagnostics remain file-local. Test-only; no production code or broad suite.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: nearest source-code `AGENTS.md`, TDD guidance, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read the source-code `AGENTS.md`, TDD skill and test-writing reference.
- Inspected `EntryCodeCollector.buildIndex()`, its injected `SyntaxAccess`, and existing in-memory fixture.
- Added a direct test where one file's syntax access throws `JDT_SYNTAX_PROTOCOL_INVALID`; it requires the collector to propagate the typed failure.
- Added a companion test proving a returned `SOURCE_PARSE_ERROR` diagnostic remains attached to its source file while the catalog retains parsed declarations.

## Current state

- `buildIndex()` currently catches every `RuntimeException` from syntax access and records `SYNTAX_UNAVAILABLE:<message>`, including `CodeEngineException` protocol/process failures. The focused contract will require the protocol failure to escape `catalog()` and will retain a separate local-diagnostic assertion.
- The focused selector ran once after parent authorization. The protocol-failure test is RED because `catalog()` returns instead of throwing; the returned-source-diagnostic test and both pre-existing tests pass.

## Changed files

- `progress/technical-entry-code-collector-protocol-test.md`
- `src/test/java/org/sourceanalysis/app/analysis/code/jdt/EntryCodeCollectorTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Preserve the broad pre-existing shared-worktree changes. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/analysis/code/jdt/EntryCodeCollectorTest.java progress/technical-entry-code-collector-protocol-test.md` | passed | No whitespace errors. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=EntryCodeCollectorTest test` | expected RED, exit 1 | 4 tests, 1 failure, 0 errors/skips; the new protocol-failure assertion reports `Expecting code to raise a throwable.` The companion local source-diagnostic assertion and both existing tests passed. Maven total time: 39.008 seconds. |

## Decisions

- Use the existing in-memory source/syntax fixture and injected `SyntaxAccess`; do not launch JDT, Node, customer tools, or modify production code.
- A helper `CodeEngineException` is invocation-level failure, while an error diagnostic returned as valid syntax data remains a localized `JavaDeclarationCatalog.fileDiagnostics()` entry.

## Blockers

- None; the targeted selector completed and the shared Maven slot is free.

## Exact next action

- Hand the expected RED to Terra for the implementation change; do not run another selector unless the parent requests it.

## Resume checks

- Re-read this progress record and check `git status --short` before edits.
- Do not alter production code, run a broader suite, or overlap another test process.

## Plan closeout destinations

- Durable decisions: technical-analysis Step02 design and JDT engine contract.
- Remaining issues: implementation belongs to Terra.
- Verification and output references: this progress record and parent-task handoff.
