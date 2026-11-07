# Progress: frontend helper parse isolation and JSX RED

- Status: COMPLETE
- Agent role: direct test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: add two direct Node helper regressions: an imported syntax-failed child must not crash independent request discovery, and valid Vue JSX must receive FILE=PARSED. Test-only; no helper implementation changes.
- Owning plan: [technical analysis CLI and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, TDD guidance, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Reviewed the current helper contract harness and confirmed the isolated syntax-error test does not cover a parsed importer referencing a failed child.
- Added the two focused JSONL boundary tests and updated the owning frontend-discovery contract to record their expectations.

## Current state

- Both named tests ran and produced the intended behavioral REDs. The imported-child case exited with status 1 and stderr `Cannot read properties of undefined (reading 'body')`; the JSX case returned FILE status `FAILED` where `PARSED` was required.

## Changed files

- `tools/frontend-syntax-helper/src/test/js/frontend-http-helper-contract.test.cjs`
- `docs/modules/technical-analysis/frontend-http-discovery.md`
- `progress/technical-frontend-parser-child-jsx-red.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `node --test --test-name-pattern='keeps independent request chains when a parsed parent imports a syntax-failed child|parses a valid Vue script containing JSX as an admitted file' src/test/js/frontend-http-helper-contract.test.cjs` | Expected RED; exit 1 | Tests: 2; pass: 0; fail: 2. Imported-child test failed because helper exited 1 with `Cannot read properties of undefined (reading 'body')`. JSX test failed because FILE status was `FAILED`, expected `PARSED`. Duration 768.581 ms. No install or customer script. |

## Decisions

- A parse-failed child remains a local FILE failure and diagnostic; the valid parsed parent must skip that child, while independent known requests remain discoverable.
- JSX support here is parser syntax recognition for the fixture, not source execution or expansion of the supported Vue analysis patterns.

## Blockers

- No test/setup blocker. Terra owns the minimal parser-isolation and JSX parser-option implementation.

## Exact next action

- Hand the exact two RED outcomes to the parent/Terra; stop without changing production code or running another test.

## Resume checks

- Re-read this progress record and inspect Git status before resuming.
- Do not modify `tools/frontend-syntax-helper/main.cjs`, install packages, or run broad Maven/Node suites.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/frontend-http-discovery.md`.
- Remaining issues: helper implementation is owned by Terra.
- Verification and output references: this progress record and parent-task handoff.
