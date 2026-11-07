# Progress: source preparation revision tests

- Status: IN_PROGRESS
- Agent role: direct-test writer
- Model: Luna / xhigh
- Started: 2026-09-25
- Last updated: 2026-09-26
- Scope: test-only Step 4 service regressions; Step 5 prepared-source reader RED is next
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Steps 4–5
- Approved inputs: root-frozen service `baseOpener` seam and `PreparedVerifiedSourceTextReader` seam; `docs/modules/source-preparation/contracts-and-storage.md` §§6.3, 7.2
- Current branch/worktree: shared `codex/source-preparation` checkout at `backend-agents/sources/source-code`

## Completed

- Read the scoped `AGENTS.md`, TDD skill and its writing-good-tests reference, source-preparation contract §6.3, and current reader/publisher/archive interfaces.
- Confirmed the test fixtures should use real canonical stores and archive, with counted source-access and staging adapters.
- Added direct constrained Git-version probe tests for explicit executable path, empty environment except deterministic locale, symlink rejection, nonzero/malformed/oversized output, and bounded timeout.
- Added a deterministic ToolIdentityFactory directory-traversal failure assertion that requires checked `IOException` rather than an unchecked stream wrapper.

## Current state

- Added a six-test `SourcePreparationRevisionTest` first batch against the frozen service seam: complete base/origin mismatch before access, source/output overlap before output creation, single-file refresh preserving unrelated inherited bytes and historical parent reopen, directory subtree replacement, offline file/directory exclusion with cumulative exclusions retained through refresh, and repairing a prior injected UNKNOWN-path attribute failure by explicitly refreshing it as a file. The final refresh case asserts that a previously excluded directory and its descendants are not reopened/re-admitted.
- UNKNOWN-kind exclusion semantics remain intentionally unasserted. The test draft uses real canonical stores and archive, with counted source-access/staging adapters.
- Added four `runtime/SourceBasisGuardTest` cases against the frozen §7 seam: exact prepared match, same-source changed-exclusion mismatch, legacy/prepared mismatch, and missing saved expected basis rejection. No request-v3 consumer dataflow test is included in this direct guard class.
- Root reported the combined Step 4/guard selector at 4/5 Step 4 and 4/4 guard; the target refresh test was added after that run. Its next targeted RED was confirmed at the service's blanket rejection of an UNKNOWN exact target, as intended. Terra is fixing this behavior; root owns the next Maven slot, and Java test files remain frozen during that run.
- Step 5 follow-on plan: after Step 4 GREEN, inspect the implemented request-v3 persistence/consumer seam and add one direct test showing the saved expected basis is round-tripped and compared to independently reopened actual basis before tool/provider calls. Do not add that test until the seam is frozen.
- Root's targeted Step 4 testCompile first reported 14 errors, including two missing existing-type imports. After adding only those imports, root confirmed the clean RED contains only the intended missing service/staging seam symbols.
- Added `runtime/SourceBasisGuardTest` with the frozen §7 seam: exact prepared match, same-source different-exclusion mismatch, legacy/prepared mismatch, and unbound expected basis rejection. Root reported the combined compile RED contains four missing-guard symbols; Terra is implementing the guard, and this Java file is frozen until the combined Step4+guard run.
- Root reports the first Step 4 batch is GREEN (6/6), the direct basis guard is GREEN (4/4), the Git fixed-commit refresh test is GREEN, and the inherited archived-blob corruption test reached the intended typed-degradation gap. After the approved package-private `baseOpener` seam was added, the offline EXCLUDE regression also passed in the root-run 9/9 Step 4 selector.
- `offlineExclusionDowngradesOnlyAnotherCorruptedInheritedFile` corrupts one non-target archived blob only after the real reader has reopened/verified the base; EXCLUDE remains offline, downgrades just that inherited file to `UNAVAILABLE` with `SAVED_CONTENT_INTEGRITY`, and preserves the explicit excluded entry plus a healthy inherited sibling.
- Added `preparedSourceTextViewDoesNotExposeExcludedEntryEvenWhenItRetainsBlobReference` to `PreparedSourcePublicationTest`, following the frozen §7.2 `PreparedVerifiedSourceTextReader(SourcePreparationReader, PreparedSourceArchive)` seam. It uses a real canonical four-file `READY_WITH_EXCLUSIONS` publication where the excluded entry deliberately retains a blob reference; the public typed view must expose only included UTF-8 bytes, map scope to `BOUNDED_PATH_SET`, set completion eligibility false, preserve the source version ID, and map a directory document to `gitMode=null` and `text/plain; charset=UTF-8`.
- No assertion is made about UNKNOWN-kind exclusion pending the user decision. No Maven command was run by this agent.

## Changed files

- `progress/source-preparation-revision-tests.md`
- `src/test/java/org/sourceanalysis/app/capture/preparation/ConstrainedGitVersionProbeTest.java`
- `src/test/java/org/sourceanalysis/app/capture/preparation/SourcePreparationToolIdentityFactoryTest.java`
- `src/test/java/org/sourceanalysis/app/capture/preparation/SourcePreparationRevisionTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/inventory/PreparedSourcePublicationTest.java`
- `src/test/java/org/sourceanalysis/app/runtime/SourceBasisGuardTest.java`
- `src/test/java/org/sourceanalysis/app/runtime/SourceBasisGuardTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Completed before edits | Shared worktree is dirty; unrelated Activity/source-preparation changes preserved |
| Step 3 probe/factory selectors (root-run) | Passed | 22/22, BUILD SUCCESS |
| `git diff --no-index --check /dev/null <new test/progress file>` | Completed | No whitespace findings in the Step 4 test or progress note |
| Static review of `SourcePreparationRevisionTest` | Completed | Five direct service cases; only frozen-but-not-yet-present service/staging/target-fragment symbols remain as expected compile RED |
| Root-run Step 4 compile RED | Confirmed by root | After the two existing-type imports were added, only intended missing service/staging seam symbols remained |
| Root-run combined Step 4/guard selector | Partial | Step 4: 4/5; guard: 4/4; root reported exclusions/service wiring under production review |
| Root-run UNKNOWN refresh RED | Confirmed by root | Fails exactly at blanket rejection of a saved UNKNOWN target; intended repair is to allow explicit file/directory refresh discovery |
| Root-run Step 4/guard GREEN | Reported by root | Step 4: 6/6; guard: 4/4; BUILD SUCCESS |
| Root-run fixed-commit/inherited-blob test | Reported by root | Git case passed; inherited corruption case failed at the intended missing typed-degradation behavior |
| Root-run offline-EXCLUDE regression | Reported by root | Combined Step 4 selector is 9/9 GREEN, BUILD SUCCESS |
| Step 5 prepared-reader targeted selector | Pending root-run | One real four-file view case; expected current missing-reader compile/behavior RED |
| `git diff --no-index --check /dev/null <new Java/progress file>` | Completed | No whitespace findings in the UNKNOWN-refresh addition, guard tests, or progress note |
| Maven tests | Not run | Root owns build scheduling |

## Decisions

- Keep all new behavior assertions on the internal typed service and real store/archive path; use test-only counted filesystem/staging adapters only at external boundaries.
- Use concrete directory fixtures for file and directory refresh/exclusion. Do not freeze `Kind.UNKNOWN` exclusion behavior.

## Blockers

- None. The Java staging-factory seam has been frozen by root; implementation may still be landing.

## Exact next action

- Wait for the root-owned prepared-reader selector; keep Java frozen during the run. Do not run Maven.

## Resume checks

- Re-read this progress file, check `git status --short`, and inspect root’s current seam/production state before further edits.

## Plan closeout destinations

- Durable decisions: `docs/modules/source-preparation/contracts-and-storage.md` §6.3 and the source-preparation README.
- Remaining issues: owning Step 4 implementation/verification handoff.
- Verification and output references: root-owned targeted Maven results.
