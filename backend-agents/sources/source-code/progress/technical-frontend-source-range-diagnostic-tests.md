# Progress: frontend source-unit and diagnostic identity tests

- Status: COMPLETE
- Agent role: direct Step03 test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: define the narrow `FrontendHttpDiscoverer` result contract for complete wrapper source-unit ranges and file diagnostic source path/hash. Test-only; no production code, Node install, customer source execution, or broad suite.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, TDD guidance, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Confirmed the existing public seam is `FrontendHttpDiscoverer` with an injected `FrontendSyntaxTool`; source-unit and source-aware file-diagnostic fields are currently absent from the result records.
- Added direct assertions that every supported wrapper's typed `sourceUnitRange` contains its call range and is marked `FUNCTION`.
- Added a file-level syntax diagnostic fixture whose path and SHA-256 must survive into the published in-memory index while an unrelated valid request remains present.

## Current state

- Test source is ready for the focused `FrontendHttpDiscovererTest` compile-time RED. Production records have not been changed. Maven execution awaits parent confirmation of the single build slot.

## Changed files

- `progress/technical-frontend-source-range-diagnostic-tests.md`
- `src/test/java/org/sourceanalysis/app/analysis/discovery/frontend/FrontendHttpDiscovererTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Preserve the shared worktree's unrelated existing changes. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/analysis/discovery/frontend/FrontendHttpDiscovererTest.java progress/technical-frontend-source-range-diagnostic-tests.md` | passed | No whitespace issues. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=FrontendHttpDiscovererTest test` | expected compile-time RED, exit 1 | 7 `testCompile` errors: missing wrapper `sourceUnitRange()`, `sourceUnitKind()` and nested `SourceUnitKind`; absent expanded `FrontendWrapperCall` constructor; absent diagnostic path/hash constructor and `sourcePath()`/`sourceSha256()` accessors. No tests ran. Maven total time: 21.993 seconds. |

## Decisions

- Keep tests on the existing typed discoverer seam with an in-memory `FrontendSyntaxTool`; do not add a new production test framework.
- Use `FrontendWrapperCall(sourcePath, sourceSha256, callRange, sourceUnitRange, sourceUnitKind, fromUnit, toUnit)` and `FrontendWrapperCall.SourceUnitKind.FUNCTION` for ordinary fixture methods.
- Represent file diagnostics as `FrontendDiagnosticRecord(code, sourcePath, sourceSha256, requestId)` with a null request ID for file-scoped syntax errors.

## Blockers

- None; the one targeted compile-time RED completed and released the Maven slot.

## Exact next action

- Hand the exact source-unit and file-diagnostic contract to Terra; the next scoped task is the Java Node process adapter test batch.

## Resume checks

- Re-read this progress record and inspect Git status before editing shared tests.
- Do not alter production code, run customer tools, install Node dependencies, overlap a build, or run a broad suite.

## Plan closeout destinations

- Durable contract: `docs/modules/technical-analysis/frontend-http-discovery.md`.
- Remaining implementation: Terra owns the Java record, helper, and adapter changes.
- Verification and output references: this progress record and parent-task handoff.
