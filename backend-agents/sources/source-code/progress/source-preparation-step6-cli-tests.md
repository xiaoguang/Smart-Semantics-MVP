# Progress: Source-preparation Step 6 CLI tests

- Status: IN_PROGRESS
- Agent role: Luna/xhigh test owner
- Model: GPT-6 Luna, xhigh
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: Direct RED tests for lightweight Step 6 `source-preparation-config-v1` / unified CLI plus confirmed Step 5 v3 `modelBatchRequest` basis-preservation consumer gap. No production edits, customer source, JDT, model, or heavy build.
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`
- Approved inputs: `docs/modules/source-preparation/cli-and-skill.md`, `README.md`, `contracts-and-storage.md`, scoped `AGENTS.md`; root-approved three-group RED matrix.
- Current branch/worktree: `codex/source-preparation`, shared dirty checkout.

## Completed

- Read the scoped repository instructions and source-preparation CLI/storage contracts.
- Sent the proposed three-group test matrix to root; root approved the matrix and requested an exact `source-preparation-result` artifact-key assertion.
- Audited Step 5 consumers: existing basis primitive/request/output tests do not cover a real v3 consumer; the existing model-batch test covers only legacy v2. Confirmed `SourceAnalysisExecution.modelBatchRequest` reconstructs through the legacy request constructor and cannot preserve `PREPARED_V1`.
- Added the v3 model-batch RED asserting request kind and all saved analysis inputs/basis are preserved while only the output artifact policy changes.
- Root's first selector confirmed the v3 test reaches the intended `ANALYSIS_RUN_SOURCE_REGISTRATION_NOT_SELECTED` failure. Fixed the pre-existing v2 test's recursive-comparison ignore path to the actual nested record component `analysisInputs.artifactPolicyRegistryRef`; no production behavior or assertions were weakened.
- Root's Step 6 CLI selector ran 3 tests: 2 expected REDs because prepare/config still route through the old parser, while invalid argument validation passed. Root's first model-batch selector exposed the v3 expected failure plus an existing v2 comparator-path fixture issue; the nested field path was corrected and is awaiting rerun.
- Audited the real Step 5 consumer boundary and proposed a bounded saved-request-vs-independent-prepared-report admission test. Existing `executeActivities` cannot be used without an out-of-scope Step02–05 material bridge, and no `SourceBasisGuard` production caller exists yet; no new consumer test was written pending root's seam ruling.
- Root redirected from inventing an unowned admission seam to Step 6 CLI coverage. Added real temporary fixed-Git source fixtures covering initial prepare, exact-commit file refresh despite dirty working-tree bytes, successful offline inspection/four lowercase artifact queries, and valid-but-wrong-root base rejection without a new run.
- Root's expanded Step 6 selector isolated temporary-root ancestor symlinks: Directory failed at `PREPARE_SERVICE`, Git at `PREPARE_COMPOSITION`. After Terra's code-path confirmation, all source/config/private-workspace/run-store fixture paths now derive from `temporaryDirectory.toRealPath()`; no production no-follow rule was changed.
- Root's next CLI selector passed the fixed-Git, first-prepare, refresh and exclusion core; remaining findings were artifact diagnostics and inspect's exclusion projection. Added safe `stage=%s` stderr diagnostics to artifact assertions. The result artifact exclusion assertion now checks readiness and `summary.excludedKnownFiles`, while the inventory artifact owns the per-file `EXCLUDED_BY_USER` assertion.
- Added a deterministic resource-limit partial-result CLI test: a named file larger than a one-byte configured budget must return nonzero while preserving SAVED/run/output references, an OPEN issue summary with code/path/actions and accurate `issuesComplete`, and the full issue from inspect/artifact.
- Added a configuration-boundary test that places `runStore` inside a physical DIRECTORY source and asserts rejection before a new run, source write, or preparation staging output.
- Root's focused selector first ran 7 CLI tests: 5 passed; the two expected REDs were (a) runStore nested under source.root not rejected and (b) JSON issue summaries still containing only issueId. The fixture formatting argument order was corrected before the selector snapshot; root handed both production findings to Terra. The next selector confirmed overlap rejection/output preservation; its only failure was a test-helper expectation that forgot `Files.walk` includes the starting directory. Changed the assertion to compare the pre/post run-store trees; the JSON issue summary remains the sole production RED.
- Tightened the partial-issue test to assert exactly one JSONL issue row and both allowed actions (`NEW_PREPARATION`, `EXCLUDE_FILE`).
- Added the root-approved Step 6 A/B/C RED set: a 21-issue capped JSON result with a complete saved-issues locator and text/inspect scope counts; an artifact `--max-bytes` refusal with safe saved identity and no absolute paths; and a symlink source-root alias whose physical target contains the preparation output path, asserting rejection before run/source/workspace changes. The Git fixture commits unsupported symlinks so issue volume is deterministic and requires no permission-based failures.

## Current state

Test-only work is approved; root owns targeted build execution. `SourcePreparationCliTest` covers minimal DIRECTORY config, partial result inspection and issues JSONL, NEW/selection validation, named offline FILE EXCLUDE, fixed-Git initial prepare and named refresh, wrong-root base rejection without a new run, all four exact lowercase artifact queries, run-store/source overlap rejection, and the root-approved A/B/C boundary set. Temporary roots are physically canonicalized to satisfy the documented no-follow ancestor boundary. `SourcePreparationRunOutputTest` covers request-basis A/output-basis B rejection; `ConfiguredSourceAnalysisRuntimeTest` has the prepared-v3 `modelBatchRequest` preservation case alongside the historical-v2 test. A/B/C were statically checked but have not yet been run; root owns the next selector.

## Changed files

- `progress/source-preparation-step6-cli-tests.md`
- `src/test/java/org/sourceanalysis/app/adapter/cli/SourcePreparationCliTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/ConfiguredSourceAnalysisRuntimeTest.java`
- `src/test/java/org/sourceanalysis/app/runtime/SourcePreparationRunOutputTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Completed before edits | Confirmed shared dirty worktree; unrelated changes preserved. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/runtime/SourcePreparationRunOutputTest.java` | Passed | No whitespace errors in the basis mismatch test change. |
| `rg -n '[\t ]+$' progress/source-preparation-step6-cli-tests.md src/test/java/org/sourceanalysis/app/adapter/cli/SourcePreparationCliTest.java src/test/java/org/sourceanalysis/app/runtime/SourcePreparationRunOutputTest.java` | No matches | No trailing whitespace in owned files. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/adapter/cli/ConfiguredSourceAnalysisRuntimeTest.java` | Passed | No whitespace errors in the v3 model-batch test change. |
| `rg -n '[\t ]+$' src/test/java/org/sourceanalysis/app/adapter/cli/ConfiguredSourceAnalysisRuntimeTest.java` | No matches | No trailing whitespace in the v3 model-batch test change. |
| `rg -n '[\t ]+$' src/test/java/org/sourceanalysis/app/adapter/cli/SourcePreparationCliTest.java` | No matches | No trailing whitespace in expanded Step 6 CLI tests after physical-root fixture correction. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/adapter/cli/SourcePreparationCliTest.java` | Passed | Exclusion artifact projection and new structured-issue/overlap tests. |
| `rg -n '[\t ]+$' src/test/java/org/sourceanalysis/app/adapter/cli/SourcePreparationCliTest.java` | No matches | No trailing whitespace after the latest direct CLI tests. |
| Root selector `SourcePreparationCliTest` | 5 pass, 2 expected RED | Failures are runStore/source-root overlap not rejected and JSON issue summary missing typed fields. |
| Static checks for the new A/B/C snapshot | No Maven run | `SourcePreparationCliTest` contains direct real-CLI fixtures/assertions; no trailing whitespace found. Await root-coordinated selector. |

## Decisions

- Exercise the existing unified process entry point with temporary directories and the shipped prep policy-set fixture.
- Cover (1) minimal DIRECTORY config plus saved/inspectable `NO_ANALYZABLE_TEXT`, (2) mutually exclusive NEW/selection/base argument validation before run creation, and (3) a second-run named FILE EXCLUDE plus inspect and exact `source-preparation-result` artifact query.
- No Maven/build is run by this agent; root owns build scheduling.
- Draft follow-up only (not yet a Java test): NEW a two-file source and retain the base report; derive an offline file exclusion after deleting the live root; verify the derived prepared-text reader exposes only the unaffected verified file while the base report still reopens unchanged. For stale-version refusal, use a saved request basis tied to the base publication and attempt to bind/use the exclusion-derived version; assert the existing saved-basis/output guard refuses it without making the historical base unreadable. Keep this at the reader/request/output seams until the relevant consumer API is frozen.

## Blockers

- Awaiting root's targeted selector for the corrected exclusion contract and new structured-issue/output-overlap REDs; do not alter Terra-owned files.

## Exact next action

Notify root that the Java test snapshot is stable for the targeted `SourcePreparationCliTest` rerun. Fix only concrete fixture or contract issues after its result. Do not run Maven from this agent.

## Resume checks

- Re-read this progress, run `git status --short`, and ensure the shared CLI/test files are not being edited during any build window.

## Plan closeout destinations

- Durable decisions: `docs/modules/source-preparation/cli-and-skill.md` and `contracts-and-storage.md` (maintained by plan owner).
- Remaining issues: source-preparation Step 6 implementation and RED/GREEN verification.
- Verification and output references: root-coordinated targeted test selector.
