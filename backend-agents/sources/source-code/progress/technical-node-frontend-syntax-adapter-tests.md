# Progress: Node frontend syntax adapter contract tests

- Status: COMPLETE
- Agent role: direct Step03 test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: define direct contracts for the existing `FrontendSyntaxTool` Node process adapter: admitted-source-only stdin, source-bound helper output, independent bad-file handling, complete wrapper source units, and fatal process/protocol/source-identity failures. Test-only; no production code, customer source execution, or dependency installation.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, TDD guidance, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Added a one-shot process test whose helper script accepts exactly one JSONL request and only the supplied R0 path, SHA-256, and source text; the synthetic repository-relative file does not exist on disk.
- Added a real framework-helper fixture test with one malformed Vue file, requiring the four independent valid requests to remain, the failed file diagnostic to retain its input hash/path, and wrapper source-unit ranges/kinds to remain explicit.
- Added direct failure cases for missing/nonzero executables, helper timeout, unknown/truncated/missing-file output, excessive stdout, and source-hash mismatch.
- Reused the existing typed `FrontendSyntaxTool`, `FrontendSyntaxInput`, and `VerifiedSourceTextSet`; no new test framework or customer Node install is involved.

## Current state

- The focused selector confirms the single missing production seam: `NodeFrontendSyntaxTool`. Source-unit and diagnostic identity APIs compiled; process and helper assertions await the adapter. No production code was changed by this test task.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/discovery/frontend/NodeFrontendSyntaxToolTest.java`
- `progress/technical-node-frontend-syntax-adapter-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check -- src/test/java/org/sourceanalysis/app/analysis/discovery/frontend/NodeFrontendSyntaxToolTest.java` | passed | No whitespace issues. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=NodeFrontendSyntaxToolTest test` | expected compile-time RED, exit 1 | Exactly 3 `testCompile` errors, all unresolved `NodeFrontendSyntaxTool` type references at lines 140, 232, and 233. No adapter assertions ran; source-unit and diagnostic identity record contracts compiled. Maven total time: 22.080 seconds. |

## Decisions

- Exercise the process through the approved constructor `NodeFrontendSyntaxTool(Path nodeExecutable, Path frameworkHelperScript, Duration timeout, int maxStdoutBytes)` and existing `FrontendSyntaxTool.scan` interface.
- Use temporary, test-owned Node scripts only to simulate process/protocol failure; use only the repository-owned helper and fixture for real parsing.
- Require `FrontendHttpDiscoveryException` codes `FRONTEND_SYNTAX_TOOL_FAILED`, `FRONTEND_SYNTAX_TOOL_TIMEOUT`, `FRONTEND_SYNTAX_PROTOCOL_INVALID`, or `SOURCE_OBSERVATION_SOURCE_MISMATCH` as applicable.

## Blockers

- None; the single targeted compile-time RED completed and released the Maven slot.

## Exact next action

- Hand the exact adapter RED to Terra; after implementation, rerun only `NodeFrontendSyntaxToolTest` when the parent allocates the Maven slot.

## Resume checks

- Re-read this progress record and inspect Git status before editing shared tests.
- Do not change production code, install dependencies, run customer source/tools, overlap builds, or run a broad suite.

## Plan closeout destinations

- Durable contract: `docs/modules/technical-analysis/frontend-http-discovery.md`.
- Remaining implementation: Terra owns the Node process adapter and helper output additions.
- Verification and output references: this progress record and parent-task handoff.
