# Progress: R3 persisted publication and fresh-reader tests

- Status: IN_PROGRESS
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Test-only R3 result-row, publication, fresh-reader, and B/Fresh consistency coverage. No production edits or build/test execution.
- Owning plan: `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-prior-r3-persistence-seams.md`
- Approved inputs: Neutral existing ontology fixtures; actual configured Step01 archive/source basis; plan and seam report.
- Current branch/worktree: Shared in-place checkout, preserving all pre-existing changes.

## Completed

- Read the persistence seam report and inspected the existing persistence and configured-runtime fixtures.
- Reported to the parent that the direct P09 persistence fixture uses synthetic Step01 identity and is not sufficient for independent physical-source reopening; recommended reusing the configured-runtime fixture with an actual Step01 archive.

## Current state

No test changes yet. Existing `OntologyCheckpointReader` has only the two-store constructor and reads catalog result rows as `ontology-use-round-result-v2`; the current publisher emits v2 rows. The actual source-aware R3 persistence path is therefore not present in the inspected code.

## Changed files

- `progress/r3-published-persistence-tests-20261029.md`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-row-reader-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/fixture inspection | Complete | Confirmed P09 default basis uses synthetic source-inventory reference; configured runtime fixture creates a real prepared-source archive. |

## Decisions

- Do not treat `OntologyP09StorageFixture.frozenStep05`'s synthetic source basis as authenticated frozen bytes.
- The positive persistence test must use the configured runtime fixture's exact Step01 archive and basis.
- Keep the existing R2/v4 control unchanged; new R3 row and source-aware reader behavior must be an explicit new-version path.

## Blockers

- Await root guidance on the narrowest exact configured-runtime setup to extend. New R3 row and source-aware reader APIs are still absent in inspected production code.

## Exact next action

After parent confirms the fixture seam, add at most one real publish/close/fresh-reader positive and one tampered-map/source negative, reusing current configured-runtime helpers.

## Resume checks

- Re-read the affected-prior R3 persistence seam report.
- Inspect current configured-runtime helper signatures before editing; these files are shared and may change while other agents implement production.

## Plan closeout destinations

- Durable decisions: `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-row-reader-tests.md`
- Remaining issues: Record any source-aware publisher/reader wiring gaps not exercised by tests.
- Verification and output references: Parent-run serialized compile/test log only.
