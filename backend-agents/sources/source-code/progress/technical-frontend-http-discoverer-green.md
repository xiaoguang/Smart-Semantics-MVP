# Progress: technical-frontend-http-discoverer-green

- Status: IN_PROGRESS
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Step02 typed `FrontendHttpDiscoverer` seam, its narrowly supported Node syntax helper after Luna's RED, and current implementation-status documentation only.
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md
- Approved inputs: Luna's four direct `FrontendHttpDiscovererTest` RED selectors and the frozen Vue fixture; no customer source, Maven, JDT, Node adapter, CLI, or model execution.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; shared dirty worktree preserved.

## Completed

- Read root, ancestor, source-scoped instructions; the frontend-module design and README; and the direct RED test.
- Confirmed the intended deep Module interface: `FrontendHttpDiscoverer.discover(FrontendHttpDiscoveryRequest) -> FrontendHttpIndex`, with injected `FrontendSyntaxTool` and no JavaScript interpreter.
- Added the minimal typed observation records, injected syntax-tool interface, typed source-mismatch exception, and concrete discoverer. The discoverer validates observation and wrapper identities/ranges against R0, preserves ordered arguments and page instances, and differentiates unresolved, backend-not-run, no-match, and exact match outcomes.
- Completed the approved R0 file-disposition closure: `FrontendSourceFileDisposition.Status`, a four-argument scan, and `FrontendHttpIndex.files()`. The syntax scan now always supplies an explicit, same-hash disposition for every configured-root admitted `.vue`/`.js` file; the old three-argument convenience and empty-set synthesis fallback are removed.
- Added nullable `baseUrlExpression` and `baseUrlStaticFallback` fields to the source-bound observation and projected request record. They preserve a dynamic client-address expression and literal fallback without changing `requestOrigin` or claiming a deployed runtime destination.
- Replaced the fixture-name prototype with finite AST relationship discovery: actual selected-source imports, Vue `components` and template refs, ref method calls, named/default mixin declarations, and the verified `getAction` → axios configuration. It accepts only the explicitly tested Vue2 Options/static-import subset, never evaluates generic JavaScript, and treats source-hash mismatch as fatal.
- Direct Node helper contract is GREEN (4/4), including full source/name renaming, local parse-failure isolation, and fatal hash mismatch; the existing parser contract is GREEN (3/3). Its only dependency remains the tool-local locked `vue-eslint-parser@10.4.1`, installed with scripts disabled. The durable README records the constrained implementation; Java process adapter, R1 publication, and Step05 connection remain deferred.

## Current state

- The named GREEN test proves the direct finite-chain, instance isolation, dynamic URL, backend-status, and source-mismatch selectors. Its unique-match status is a unique selected backend method/path candidate, not proof of a dynamic runtime base URL or deployed destination. The next base-URL contract must preserve that limitation without discarding a static-path candidate.
- The named Java GREEN additionally proves explicit FILE closure and base-URL field projection. The Node helper emits independent good-file HTTP results when an admitted peer has a syntax failure, but lacks the separately planned complete source-unit range and granular relation-limitation records.

## Changed files

- progress/technical-frontend-http-discoverer-green.md
- src/main/java/org/sourceanalysis/app/analysis/discovery/frontend/ (new typed frontend discovery Module)
- docs/modules/technical-analysis/frontend-http-discovery.md
- docs/modules/technical-analysis/README.md
- tools/frontend-syntax-helper/main.cjs
- tools/frontend-syntax-helper/src/main.cjs
- tools/frontend-syntax-helper/package.json
- tools/frontend-syntax-helper/package-lock.json

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Luna's direct `FrontendHttpDiscovererTest` RED compilation | recorded by task owner | only absent typed frontend discovery symbols |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=FrontendHttpDiscovererTest test` | initial GREEN: 4 tests, 0 failures, 0 errors, 0 skipped | Luna corrected the fixture marker; the named direct Module test completed in 11.497s |
| `npm install --ignore-scripts` in `tools/frontend-syntax-helper` | passed | installed only tool-owned locked `vue-eslint-parser@10.4.1`; 0 audit vulnerabilities and no customer script execution |
| `node --test src/test/js/frontend-http-helper-contract.test.cjs` | passed: 4 tests, 0 failures | real-shaped source, full identifier/path rename, local parse-failure isolation, and fatal source-hash mismatch; duration 1.457s |
| `node --test src/test/js/vue2-parser-contract.test.cjs` | passed: 3 tests | pinned parser version, finite AST positions, and recoverable template handling |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=FrontendHttpDiscovererTest test` | combined RED: exit 1 at test compilation | 7 missing-symbol/constructor errors for the new baseURL record contract; selectors did not run until production code existed |
| same named Maven command | combined GREEN: exit 0 | 8 tests, 0 failures, 0 errors, 0 skipped; validates explicit-empty FILE rejection and baseURL projection |

## Decisions

- The concrete discoverer owns validation, stable projection, and entry matching; `FrontendSyntaxTool` owns only finite source-bound observation production.
- Backend-not-run, no-match, unresolved request, and source-identity mismatch remain distinct outcomes.

## Remaining boundaries

- The helper has no complete source-unit range and no per-stage relation-limitation records; both require their own direct RED/GREEN batch. Java process adaptation, R1 publication, and Step05 connection remain out of scope.

## Exact next action

- Wait for a separately supplied direct RED before adding source-unit ranges, Java process adaptation, R1 publication, or Step05 connection.

## Resume checks

- Re-read this file, verify the shared worktree status, inspect Luna's direct test for concurrent edits, and check direct-test authorization.

## Plan closeout destinations

- Durable decisions: docs/modules/technical-analysis/frontend-http-discovery.md and docs/modules/technical-analysis/README.md
- Remaining issues: production Node adapter, CLI/R1 persistence, and Step05 connection remain explicitly deferred.
- Verification and output references: named `FrontendHttpDiscovererTest` only, when root grants the serial Maven slot.
