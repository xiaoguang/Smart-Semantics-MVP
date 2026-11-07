# Progress: prepared-source terminal lifecycle gate test

- Status: RED_CONTRACT_WRITTEN_NOT_RUN
- Agent role: focused source-preparation test author
- Scope: one regression test, its existing test fixture helper, and this progress file; no production edits and no Maven
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, source-selection consumer gate
- Fixed boundary: temporary canonical-store fixtures only; no customer-source scan, JDT, Activity, process, or model calls

## Completed

- Added a configured `repository-run-config-v4` regression case where a READY prepared-source run has saved its publication and run output but remains `RUNNING`.
- The case requires `reopenConfiguredSelectedSourceBasis` to reject that run with `SOURCE_PREPARATION_NOT_FINISHED` and confirms the persisted run remains `RUNNING`.
- Added a `finishRun` fixture option while retaining the existing helper behavior for all current callers. The new fixture identity is hexadecimal (`1`).

## Verification

| Check | Result |
|---|---|
| Static fixture and lifecycle inspection | PASS: saved READY output, fresh report reopen, and `RUNNING` lifecycle are asserted before the configured gate call |
| `git diff --check` | PASS: checked tracked changes and the two untracked task files |
| Maven / test execution | NOT RUN, as assigned |
| Production code changed | NO |

## Exact next action

Run `git diff --check`, inspect the focused diff, and hand the RED contract to the production owner for the lifecycle guard and targeted test run.

## Resume checks

- Confirm the test reaches the configured v4 reopen seam only after verifying READY output is persisted and run lifecycle remains `RUNNING`.
- Keep Maven command count at zero for this task.
