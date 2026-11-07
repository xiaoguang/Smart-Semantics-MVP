# Progress: V12 fast fixture correction

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Make the existing V12 frontend freeze test explicitly request its asserted fast tier. Test/report only; no production edits or test/build execution.
- Owning plan: Parent's T2B fixture correction.
- Approved inputs: Existing parser contract (`--service-tier fast`) and root's baseline test log.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Added the actual supported explicit fast option pair `--service-tier fast` to only `frontendRegisteredStartFreezesFinalUseRefsAndClosedV12Orchestration`.
- Updated the affected-freeze report with the root-reported immutable baseline failure and the fixture-only correction.

## Current state

- Other starts and default-tier assertions remain unchanged. No tests/builds were run here.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyScopedSelectionFreezeTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-freeze-tests.md`
- `progress/fresh-v12-fast-fixture-correction-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Parser source inspection | Read-only | `--service-tier fast` is the explicit fast selection; omitted tier stays default. |
| Tests/build | Not run | Root owns verification; baseline failure is in `reports/t2-historical-speed-baseline.log`. |

## Decisions

- Use the real supported CLI option rather than inventing a bare `--fast` flag.
- Keep the existing assertion that the frozen binding is fast.

## Blockers

- None.

## Exact next action

- Root to rerun the affected V12/V16 selectors serially.

## Resume checks

- No production default or unrelated fixture was changed.

## Plan closeout destinations

- Durable decisions: existing CLI option contract.
- Remaining issues: none for this fixture correction.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-freeze-tests.md`.
