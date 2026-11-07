# Progress: affected-task CLI freeze tests

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add at most two actual CLI start/freeze tests for `--affected-task-ref`; tests only, no test/build execution.
- Owning plan: Parent's T2B actual CLI freeze task; capacity seam report in `.workspace/fresh-recognition-thin-remediation-20261029/reports/capacity-seams.md`.
- Approved inputs: Existing `OntologyScopedSelectionFreezeTest` fixture/helpers and program-generated page selection/manifest.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Added a positive configured-CLI start selector for a generated selected LOCAL task and a negative selector for generated out-of-scope and selected non-LOCAL task refs.
- The positive case compares the filtered V16 freeze with a baseline full-scope start from the same prepared fixture, including selection, expansion and receipt; both assert no Provider marker. The negative case uses an out-of-scope LOCAL task and a generated non-LOCAL task from the full manifest; the latter is also outside the SINGLE selected scope, so it does not isolate kind validation.
- Documented selectors and fixture boundaries in `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-freeze-tests.md`.

## Current state

- Tests are ready for root's serial RED/compile check. Source inspection shows `OntologyConfiguredRuntime` currently rejects every nonempty affected filter with `AFFECTED_TASK_EXECUTION_UNAVAILABLE`.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyScopedSelectionFreezeTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-freeze-tests.md`
- `progress/fresh-affected-freeze-tests-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Read-only | Target test file was already untracked in the shared checkout. |
| Source inspection | Read-only | `ConfigFixture.createComplete` builds synthetic prepared inputs; CLI `start` is the test entry. |
| Tests/compile/build | Not run | Root owns serial verification. |

## Decisions

- Derive valid/invalid refs from the saved fixture's issued manifest, not hard-coded business task IDs.
- Use a baseline queued start in the same configured fixture to preserve exact fixture identity and derive the real LOCAL ref.
- Keep the older V12 assertions unchanged; expect the new path to freeze V16.

## Blockers

- Root ran the focused RED check; the positive selector failed at the expected unsupported-filter guard. The initial negative setup had no non-LOCAL task inside the SINGLE scope, so it was revised to use a non-LOCAL task from the full persisted manifest and to disclose the resulting coverage boundary.

## Exact next action

- Root to rerun the revised negative selector, then run the focused selectors after T2B implementation is ready. Add a separate catalog-scope wrong-kind fixture if required.

## Resume checks

- No tests/builds were run in this assignment.

## Plan closeout destinations

- Durable decisions: parent T2B acceptance criteria.
- Remaining issues: current execution guard and V16 freeze/reopen wiring.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-freeze-tests.md`.
