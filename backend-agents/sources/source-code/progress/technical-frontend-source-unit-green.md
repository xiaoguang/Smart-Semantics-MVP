# Progress: technical-frontend-source-unit-green

- Status: IN_PROGRESS
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Scope: Narrow Step03 data contract only: source-unit identity/range on frontend wrapper edges and source-bound frontend diagnostics. No Node process adapter, R1 persistence, CLI, JDT, Maven preparation, or generic frontend interpretation.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; shared dirty worktree preserved.

## RED contract

- Luna recorded the direct `FrontendHttpDiscovererTest` compile RED: seven missing symbols for `FrontendWrapperCall.sourceUnitRange/sourceUnitKind`, its seven-argument constructor, and source-bound `FrontendDiagnosticRecord` fields.
- The frozen source-unit kinds are `FUNCTION`, `TEMPLATE`, `STATIC_DECLARATION`, and `FILE_FALLBACK`. A source unit must be from the same admitted R0 document and contain its wrapper call range.

## Intended minimal change

- Extend only the existing wrapper and diagnostic records and validate their R0 identities/ranges in `FrontendHttpDiscoverer`. Derived observation diagnostics use the page source identity.
- Defer Node helper output, Node process invocation, persistence, and all syntax-linking behavior until their independently supplied RED tests.

## Current result

- `FrontendWrapperCall` now has `sourceUnitRange` and `SourceUnitKind`; `FrontendDiagnosticRecord` now carries `code, sourcePath, sourceSha256, requestId` with nullable request id.
- `FrontendHttpDiscoverer` verifies every scan diagnostic against admitted R0, verifies wrapper call and source-unit ranges against the same source, and rejects a source unit that does not contain its call. Observation-derived diagnostics use page path/hash.
- Node helper source-unit/diagnostic emission, the Node process adapter, R1 persistence, and Step05 remain explicitly deferred.

## Verification plan

- Run only offline `FrontendHttpDiscovererTest` after the patch, using the single Maven slot approved by root.

## Verification

| Command | Result | Evidence |
| --- | --- | --- |
| Luna's offline `FrontendHttpDiscovererTest` RED | recorded by task owner | 7 test-compile errors for the absent source-unit and diagnostic contract |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=FrontendHttpDiscovererTest test` | passed | 9 tests, 0 failures, 0 errors, 0 skips; Surefire 0.294s, Maven 35.370s |
