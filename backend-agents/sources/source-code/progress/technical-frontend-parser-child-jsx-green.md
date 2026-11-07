# Progress: technical frontend parser child/JSX green

- Status: COMPLETE — two minimal helper changes and Node-only verification finished.
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Scope: Make the existing finite frontend helper tolerate a syntax-failed imported child as a local FILE/diagnostic result, and parse already-supported Vue JSX syntax. Do not add a parser, interpreter, or navigation mode.
- Approved REDs: direct Node contracts show `declaredExport(child)` dereferencing a missing AST prevents unrelated requests, and valid Vue JSX receives FILE `FAILED`.

## Minimal design

- `declaredExport` returns no declaration when the known admitted file has no AST; the existing caller then omits only that unresolved child relation while the FILE/DIAGNOSTIC records remain intact.
- The helper enables `vue-eslint-parser`'s existing `ecmaFeatures.jsx` option. It still only extracts the finite supported patterns and never evaluates JSX/source code.

## Verification plan

- Run the two named Node selectors, then the two helper contract files. No Maven, installation, customer runtime, or broader project test is needed.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `node --test --test-name-pattern='parsed parent imports a syntax-failed child' src/test/js/frontend-http-helper-contract.test.cjs` | GREEN | 1 test, 0 failures; the child remains FAILED with its source-bound diagnostic while independent requests remain. |
| `node --test --test-name-pattern='valid Vue script containing JSX' src/test/js/frontend-http-helper-contract.test.cjs` | GREEN | 1 test, 0 failures; valid JSX is PARSED with no file diagnostic. |
| `node --test src/test/js/frontend-http-helper-contract.test.cjs src/test/js/vue2-parser-contract.test.cjs` | GREEN | 10 tests, 0 failures/errors/skips; no installation or customer script execution. |
| `git diff --check` | GREEN | No whitespace errors. |

## Changed files

- `tools/frontend-syntax-helper/main.cjs`
- `docs/modules/technical-analysis/frontend-http-discovery.md`
- `progress/technical-frontend-parser-child-jsx-green.md`
