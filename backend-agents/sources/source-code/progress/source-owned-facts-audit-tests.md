# Progress: source-owned-facts audit tests

- Status: COMPLETE
- Agent role: Luna/xhigh test author
- Model: Luna/xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Four focused thin-interface regressions for the private source-owned-facts experiment
- Owning plan: `docs/modules/evidence-ontology/source-owned-facts-experiment-20261017.md`
- Approved inputs: frozen neutral fixtures, `test_owned_adapter.py` helpers, read-only `owned_adapter.py`, and the scoped experiment design
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; pre-existing unrelated changes preserved

## Completed

- Ran `git status --short --branch` before inspection.
- Read the repository, backend, and source-scoped instructions and the experiment design.
- Confirmed the target adapter and existing 12-test helper module are present.
- Added exactly four focused regressions in `.workspace/source-owned-facts-20261017/test_owned_regressions.py`.
- Covered old-flow scope migration, Schema wording and fresh-process round-trip, invalid raw save/reopen/drift, and pair virtual-view/raw-wire preservation.

## Current state

- The requested regression file and this progress file are complete.
- The four tests use `_load_module`, `_case`, `_pair_validation`, and the existing saved-tree helper from the existing test module.
- No product code, existing tests, historical answers, network, model, or customer build will be touched.

## Changed files

- `progress/source-owned-facts-audit-tests.md`
- `.workspace/source-owned-facts-20261017/test_owned_regressions.py` (ignored by the existing `.workspace/` rule)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short --branch` | PASS | Existing worktree changes recorded; no task files existed before this progress file. |
| `python3 -c 'ast.parse(...)'` on the new Python file | PASS | Syntax parsed without importing or executing the tests. |
| `git diff --check` on scoped paths | PASS | No whitespace errors. |
| Tests | NOT RUN by instruction | No test command will be executed. |

## Decisions

- Add exactly four `test_` methods in `.workspace/source-owned-facts-20261017/test_owned_regressions.py`.
- Keep helper functions local to the new file only; do not edit `test_owned_adapter.py`.
- Use a local subprocess only inside the Schema regression, as explicitly requested; it will import only the frozen local adapter and read a disk JSON Schema.

## Blockers

- None currently.

## Exact next action

Hand off the two requested files. The adapter and existing 12 tests remain unchanged; test execution is intentionally left to the authorized root runner.

## Resume checks

- Confirm only the new regression file and this progress file were written by this task.
- Confirm no test, build, network, model, or customer command was run.

## Plan closeout destinations

- Durable decisions: owning experiment design if required by the plan owner.
- Remaining issues: report in final handoff; do not modify adapter code.
- Verification and output references: this progress file and the new regression test file.
