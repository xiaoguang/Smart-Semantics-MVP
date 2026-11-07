# Progress: selected prepared-source reader for current correction

- Status: COMPLETE
- Agent role: bounded selected-source reader implementation
- Model: inherited task model
- Started: 2026-11-01
- Last updated: 2026-11-01
- Scope: authenticated selected-entry text reading, focused fixture coverage, one source contract update; preserve original full reopen and unrelated changes
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: existing prepared-source publication, SourcePreparationReader, PreparedSourceArchive, source revision fixture
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; shared dirty baseline preserved

## Completed

Read scoped instructions, approved child plan, prepared text reader and archive authentication chain. Existing revision fixture provides real install/reopen with immutable archive bodies. Parent approved narrow metadata-only source/archive/link seams. The single focused test compiled and failed with the intended missing-overload AssertionError before production edits. Implemented exact path selection, shared complete metadata/publication authentication and per-selected-body verification; removed RED reflection. Three new typed selectors plus the directly covering existing exclusion case passed.

## Current state

The bounded task is complete and the serial slot has been released. The selected reader retains the complete metadata basis, rejects invalid selections and opens only chosen bodies. Archive publication-link authentication has its own metadata-only companion to avoid a nested full-content reopen. Root must wire the selected overload into the current-correction consumer and verify the real PREPARED_V1 chain; this task makes no claim that root integration or the parent plan is complete.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/inventory/PreparedVerifiedSourceTextReader.java`
- `src/main/java/org/sourceanalysis/app/analysis/inventory/SourcePreparationReader.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/PreparedSourceArchive.java`
- `src/test/java/org/sourceanalysis/app/capture/preparation/SourcePreparationRevisionTest.java`
- `docs/modules/source-preparation/contracts-and-storage.md`
- This progress file.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` before edits | Inspected | Existing dirty workspace, including unrelated tracked and untracked work, preserved |
| Source/API and existing fixture inspection | Complete | Full SourcePreparationReader currently authenticates every accepted blob through archive.reopen |
| Java17 direct compile + `SourcePreparationRevisionTest#reopensOnlySelectedPreparedTextAndKeepsCompleteInventoryBasis` | Intended RED | Compile exit 0; JUnit 1/1 FAIL with missing selection overload AssertionError; receipts `.workspace/selected-source-reader-current-correction-20261101/red/` |
| Java17 direct compile of three changed main files + revision fixture, policy fixture and existing DirectJUnit runner | PASS | Both compile commands exit 0; exact commands/outputs in `.workspace/selected-source-reader-current-correction-20261101/green/` |
| Three new selected-source selectors + existing `offlineExclusionMakesGoodInheritedFileReadableAndLeavesProblemBaseUnchanged` | PASS | 4 tests successful, 0 failed, 6.5s; `green/2-output.log` |
| `git diff --check` over assigned tracked files | PASS | No whitespace errors |

## Decisions

- Use the existing revision fixture and direct Java 17/JUnit route; no Maven/full suites.
- Establish behavioral RED before production edits. Heavy verification waits for the parent's serial slot.
- Generated product content: none.
- Metadata-only reopens verify complete publication/M1/M2 closure, private facts/manifest, inventory/source identity and controls. They do not authenticate unselected body bytes. `archive.open` verifies every selected body registration/length/SHA-256; the text reader also enforces UTF-8.
- Full reopen methods retain full-body verification. A deleted unselected blob is unreadable by construction; selected reading succeeds while original full reopen fails in the same real fixture.

## Blockers

None. Parent explicitly approved the two metadata-only seams; old full reopen stays unchanged in meaning. Parent also confirmed the real target is PREPARED_V1. The serial verification slot was released after RED.

## Exact next action

Parent integrates the selected overload using `green/main` ahead of its existing formal classpath, then runs only directly relevant current-correction checks in the serial verification slot. No additional work remains in this bounded reader task.

## Resume checks

Read this file, check scoped Git status and parent coordination, verify no concurrent compilation before running direct checks.

## Plan closeout destinations

- Durable decisions: docs/modules/source-preparation/contracts-and-storage.md
- Remaining issues: parent-owned current correction plan and backlog
- Verification and output references: `.workspace/selected-source-reader-current-correction-20261101/{red,green}/`; parent delivery review

Keep this handoff while the plan is active. At whole-plan closeout, consolidate the information above into its durable destinations and remove the temporary task file.
