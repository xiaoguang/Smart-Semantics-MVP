# Progress: ontology-refinement-runtime

- Status: BLOCKED — Runtime2 fixture still supplies legacy selection-root IDs instead of persisted use-task IDs
- Agent role: T08 configured runtime and CLI integration
- Model: Terra / xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: Configured `ontology-refinement` lifecycle dispatch in the assigned CLI/runtime files, plus its runtime-status documentation.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md`
- Approved inputs: Frozen configured-run inputs, the refinement plan, and existing persisted ontology artifacts only. No live model or customer execution is authorized.
- Current branch/worktree: Shared source-code worktree; preserve unrelated in-progress changes.

## Completed

- Read the source-scoped instructions, assigned dispatch brief, approved plan sections, runtime architecture status, and root coordination inbox.
- Confirmed the expected progress handoff did not yet exist; created this required handoff.
- Added the agreed public three-argument reader constructor: v3 outputs remain on their
  output-policy store while immutable v2-base reading uses the exact historical-policy store.

## Current state

- Implementing the private v9 refinement branch before the v8/source-loader path. The executor
  now has an isolated zero-task context branch before any source/corpus loading.
- The context now supplies one exact baseline for both zero-task and nonzero refinement. Nonzero
  overlays retain that baseline and append only complete, byte-round-trippable raw captures read
  from the private model-job store; missing or truncated captures fail closed.
- The logged compile RED was corrected by qualifying the enclosing SHA-256 helper from the
  `RefinementPlan` record.
- The narrow Java 17 compile/test lease has been released after the serialized focused checks.
  No Maven, business-model calls, or commits were run.
- The Runtime2 run reached V9 after the fixture's actual base completed, then failed closed
  because its plan named old selection roots rather than validated use-task IDs. Scope IDs are
  checked against the exact reopened full manifest basis (first or validated catalog/joint
  manifest); saved LOCAL outcomes remain valid without a pair index, and unknown IDs still fail.
  The reader uses the existing typed refined renderer for HTML/Markdown.
- The test plan still supplies `oldTaskRefs.singleTaskRefs`, which are pre-use selection roots,
  rather than the exact saved use-task closure. It therefore fails the required V9 input boundary
  before any provider call. A corrected fixture must derive the full closure from reopened saved
  first-round/pair outcomes; this runtime task does not edit tests or relax the boundary.

## Changed files

- `progress/ontology-refinement-runtime.md`
- `runtime/OntologyRefinementExecutionContext.java`
- `runtime/PersistedOntologyRunExecutor.java`
- `runtime/OntologyArtifactReader.java`
- `adapter/cli/OntologyConfiguredRuntime.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read coordination inbox | PASS | T08 owns runtime/CLI; tests and compilation remain with root. |
| Diff whitespace check | PASS | Runtime integration edits contain no whitespace errors. |
| Narrow Java 17 compilation | PASS | Six leased runtime/provider sources compile against immutable `t04-t07-integrated-current` classpath; only existing deprecated-API note remains. |
| First Runtime2 snapshot run | BLOCKED | 0/2: V9 start rejected valid persisted first-round local scope at reader `requireExactScope`; diagnostic run confirmed the base itself completed first. |
| Serialized Java 17 recompilation | PASS | Seven owned runtime/provider/reader sources compile against immutable `t04-t07-integrated-current` classpath; only existing deprecated-API note remains. |
| Second Runtime2 snapshot run | BLOCKED | 0/2: fixture plan contains old selection IDs, not exact saved use-task refs; the strict reader stops before provider execution. |
| Serialized CanonicalBase3 snapshot run | PASS | `OntologyRefinementCanonicalBaseTest`: 3 tests, 3 pass, 0 fail; the unknown-manifest-task rejection remains green. |

## Decisions

- New refinement handling must dispatch before v8 preparation and old source/corpus planning, preserving strict v6/v8 behavior.
- Typed overlay/projection/refiner APIs remain owned by the designated worker; this integration will use only agreed public seams.
- A zero-task plan creates an explicit candidate-only effective catalog: source records remain
  metadata, all semantic arrays are empty, and adoption/review/formal-admission states are
  separately withheld. An externally verified historical effective catalog can be supplied by a
  later adapter only when it exactly binds source basis, scope, base checkpoint, and raw artifacts.
- Refined views are derived only after the strict V3 reopen, with the catalog payload retained as
  their artifact reference; no provider call or new presentation model is introduced.
- The scope check uses the exact reopened full manifest basis (the first manifest or a validated
  catalog/joint manifest), not a pair-only index or cache/name equivalence. It preserves separate
  source/version/manifest provenance and rejects unknown IDs.

## Blockers

- The finite verified historical-replay adapter is not yet available; integration must stay closed rather than trusting arbitrary final JSON.
- Runtime2 requires its fixture plan to use the exact persisted use-task closure. The current
  fixture's `oldTaskRefs.singleTaskRefs` are old selection roots, so accepting them would weaken
  source/task identity binding.

## Exact next action

- Await the test-owner fixture update that derives Runtime2's plan scope from the exact saved
  use-task closure, then rerun Runtime2 through the serial verification lock. The released lease
  permits root's pending heavy verification to continue.

## Resume checks

- Re-read `.workspace/ontology-two-layer-implementation-20261023/development/t08-runtime-finish/root-inbox.md` before every edit, verification handoff, and final response.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/layered-architecture.md`
- Remaining issues: root coordination inbox and plan backlog
- Verification and output references: root-owned direct verification records
