# Progress: source-preparation Step 4 revisions GREEN

- Status: IN_PROGRESS
- Agent role: Terra/xhigh production implementation
- Model: GPT-5
- Started: 2026-09-25
- Last updated: 2026-09-25
- Scope: Step 4 FILE/DIRECTORY refresh and offline exclusion; a saved UNKNOWN target may be refreshed under its explicit FILE/DIRECTORY request to discover its actual kind. UNKNOWN exclusion remains fail-closed pending the user ruling. Also includes the root-authorized standalone Step 5 source-basis guard.
- Owning plan: `docs/plans/source-preparation-implementation-plan.md` §4
- Approved inputs: scoped `AGENTS.md`; source-preparation README/contracts §6.3; frozen Step 4 brief; root-confirmed clean `SourcePreparationRevisionTest` RED.
- Current branch/worktree: `codex/source-preparation` in the formal source-code directory.

## Completed

- Read the Step 4 brief, frozen constructor/fragment/staging signatures, saved archive/reader/publisher contracts, current directory and fixed-Git readers, and Luna’s five focused direct RED cases.
- Root confirmed the clean RED: test compilation failed only on the absent `SourcePreparationService`, `SourcePreparationStagingFactory`, and `SourcePreparationStaging` seam (nine errors).
- Added the package-internal staging and target-fragment types, target-only reader method, directory and fixed-Git target-read implementations, and the service composition path. The service reopens and compares the full saved base before source/staging access, performs lexical source/output overlap preflight, uses no staging/origin access for EXCLUDE, and routes every result through the Step 3 publisher.
- Root’s Step 4 selector also captured the separate clean `SourceBasisGuardTest` RED at test compile. Added only the frozen standalone `runtime.SourceBasisGuard.requireMatch`: null expected binding rejects as `SOURCE_BASIS_NOT_BOUND`; any non-equal actual rejects as `SOURCE_BASIS_MISMATCH`; exact equality passes. No consumer/configuration/CLI wiring is included.
- The first combined run passed `SourceBasisGuardTest` 4/4 and four of five revision cases. Its sole error proved a representation mismatch at the derived-request boundary: archive reopening sorts path-valued exclusions, while immediate callers retain insertion order. `SourcePreparationRequestValidator` now compares declared/effective exclusions as exact target sets; request construction already rejects duplicate literal paths, so this preserves membership and kind equality without accepting omissions.
- Root’s next Step 4 boundary RED confirmed that fixed-commit refresh already reads only the saved exact commit and target blob. The remaining failure was intentional: a blob corrupted after base reopening caused the inherited-byte reader to throw before it could form a derived result.
- Root then captured the offline EXCLUDE integrity case as a clean test-compile RED: the only missing symbol was the frozen nine-argument package constructor that supplies a test-only base opener after a real base reopen.

## Current state

- Root’s direct Step 4 revision selector is green: all nine cases pass, including the deterministic offline EXCLUDE inherited-blob downgrade. Root owns the only Maven slot for subsequent changes.
- A REFRESH may select an exact saved `Kind.UNKNOWN` path, using its declared FILE/DIRECTORY target kind only to scope the new observation. The merged result recomputes `enumerationComplete` from remaining unknown subtrees rather than inheriting the parent’s prior incomplete state. An exact UNKNOWN EXCLUDE remains rejected until the user’s scope decision is recorded.
- Every derived result validates each inherited accepted entry (REFRESH does so after target observation; offline EXCLUDE does so without origin or staging access). A bad inherited frozen blob becomes one deterministic `SAVED_CONTENT_INTEGRITY` / `READ_SAVED_CONTENT` file issue and `UNAVAILABLE` entry in the new result; only that entry loses its inheritance, while verified peers remain eligible for archive installation. Strict full archive reopening still verifies every accepted blob.

## Changed files

- `src/main/java/org/sourceanalysis/app/capture/preparation/SourcePreparationService.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/SourcePreparationStaging.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/SourcePreparationStagingFactory.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/SourcePreparationTargetFragment.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/SourceOriginReader.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/DirectorySourceOriginReader.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/GitSourceOriginReader.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/PreparedSourceArchive.java`
- `src/main/java/org/sourceanalysis/app/runtime/SourceBasisGuard.java`
- `progress/source-preparation-revisions-green.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root targeted `SourcePreparationRevisionTest` RED | expected test-compile failure | 9 errors solely for the frozen, absent service/staging symbols after Luna corrected two test imports |
| Root targeted `SourcePreparationRevisionTest` attempt | expected test-compile blockage | concurrent `SourceBasisGuardTest` exposed four separate missing guard-symbol errors before Step 4 behavior could run |
| Root combined `SourceBasisGuardTest,SourcePreparationRevisionTest` | partial GREEN | guard 4/4 passed; Step 4 core 5/5 passed; the later UNKNOWN REFRESH case failed only at the intentional blanket UNKNOWN rejection, before any target observation |
| Root Step 4 fixed-Git/inherited-blob boundary RED | expected partial RED | fixed-Git case passed; corrupted inherited blob threw from `PreparedSourceArchive.open` before a derived `SAVED_CONTENT_INTEGRITY` result could be published |
| Root offline EXCLUDE integrity RED | expected test-compile failure | only the frozen nine-argument `SourcePreparationService` test seam was absent |
| Root direct `SourcePreparationRevisionTest` GREEN | GREEN | 9/9 passed, including fixed-commit refresh, refresh downgrade, and offline EXCLUDE downgrade |

## Decisions

- Keep typed target fragments internal to the capture seam. The service alone merges target facts with the saved parent, computes the derived result, and publishes it.
- A refresh reads only selected target paths/blobs; inherited accepted bytes are reopened through the frozen archive and mapped from their unchanged parent entry.
- EXCLUDE is an offline saved-result transformation: it creates no staging boundary and never stats, lists, or opens the origin root.
- The standalone `SourceBasisGuard` does no source reopening or consumer wiring; it compares only caller-supplied complete `SelectedSourceBasis` values.

## Blockers

- UNKNOWN EXCLUDE scope semantics remain pending the root’s recorded user decision. Refreshing an exact UNKNOWN target is now bounded by the caller’s explicit FILE/DIRECTORY target kind and re-observes only that target.

## Exact next action

- Wait for Luna’s frozen Step 5 reader RED before changing production Java; retain the Step 4 snapshot and do not infer UNKNOWN EXCLUDE semantics.

## Resume checks

- Recheck `git status --short`; preserve unrelated Activity/JDT/Process/model/database work and the Step 3 production files.

## Plan closeout destinations

- Durable decisions: `docs/modules/source-preparation/README.md` and `contracts-and-storage.md` §6.3.
- Remaining issues: Step 4 UNKNOWN scope ruling and later direct coverage from the approved plan.
- Verification and output references: root-owned direct Maven results.
