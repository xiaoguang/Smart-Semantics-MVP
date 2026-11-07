# Progress: Node frontend syntax tool green

- Status: COMPLETE
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Scope: Implement only the typed `FrontendSyntaxTool` Node process adapter and the repository-owned helper's source-unit/diagnostic JSONL fields. No customer Node execution, dependency installation, R1 persistence, CLI wiring, JDT, or generic process framework.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; shared dirty worktree preserved.

## RED contract

- Luna ran `NodeFrontendSyntaxToolTest` offline in 22.080 seconds. It stopped at test compilation with exactly three missing `NodeFrontendSyntaxTool` symbol errors; the Java source-unit and diagnostic record contracts already compiled.
- The seven direct tests require one JSONL request containing only admitted selected R0 text, complete `FILE` closure, source-bound request/diagnostic projection, and stable fatal handling for process, timeout, protocol, output-cap, and source-identity failures.

## Intended minimal change

- Add a single `NodeFrontendSyntaxTool` implementation. It launches only the supplied repository-owned helper with a parameter array, closes one UTF-8 JSONL stdin request, bounds stdout, and validates every returned record against the supplied R0 document map before constructing existing typed records.
- Extend the existing finite helper output only: every wrapper segment carries its actual enclosing AST source unit and kind; parse diagnostics carry source path/hash and a null request id. No new syntax patterns or evaluator are introduced.

## Implemented

- Added `NodeFrontendSyntaxTool`, a one-shot `FrontendSyntaxTool` implementation. It sends only selected R0 `.vue`/`.js` text in one JSONL request; it never opens a customer checkout or customer Node dependency tree.
- The adapter requires exactly one source-identity-matching `FILE` result for each selected input, decodes helper offsets as UTF-16 Java `String` positions, calculates lines from that frozen text, and maps the finite request/wrapper/binding/diagnostic records to existing types.
- The helper now emits wrapper `sourceUnitRange`/`sourceUnitKind` from the enclosing AST function or static declaration. Its only FILE_FALLBACK is the complete input file range. Its parse diagnostics now carry source path/hash and a null request id (with the prior `path` field retained for the already-existing helper contract reader).
- Process start/nonzero exit, confirmed timeout, malformed/oversized/incomplete output, and source mismatch remain distinct typed outcomes. Timeout cleanup waits up to 250ms after forceful termination; failure to observe termination is a tool failure rather than a successful cleanup claim.

## Verification

| Command | Result | Evidence |
| --- | --- | --- |
| Luna's offline `NodeFrontendSyntaxToolTest` RED | recorded by task owner | 3 missing `NodeFrontendSyntaxTool` type errors; Java source-unit/diagnostic contracts compiled; Maven 22.080s |
| `node --check tools/frontend-syntax-helper/main.cjs` | passed | Helper syntax accepted by Node. |
| `node --test tools/frontend-syntax-helper/src/test/js/frontend-http-helper-contract.test.cjs` | passed | 4 tests, 0 failed; 1.280s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=NodeFrontendSyntaxToolTest test` | passed | Initial GREEN: 7 tests, 0 failures/errors/skips; Surefire 2.377s, Maven 54.547s. |
| same Maven selector after bounded-termination/FALLBACK review patch | passed | Final GREEN: 7 tests, 0 failures/errors/skips; Surefire 2.107s, Maven 37.156s. |

## Remaining scope

- The adapter has no R1 producer, saved frontend index, cross-run reader, CLI wiring, or Step05 frontend-unit consumer. It does not make the limited syntax discovery part of `collect-code` yet.
- No customer npm/install/script, customer Maven/JDT/model, or broad suite was run.
