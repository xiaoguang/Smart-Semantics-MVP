# Progress: ontology-use-manifest-wire-order

- Status: IN_PROGRESS
- Agent role: Terra bounded production follow-up
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: `UseTaskManifest.java` persisted-reopen native-array canonical-order guard and Section 9 of the native-capacity addendum only
- Owning plan: P09 manifest wire-order guard, `ontology-use-implementation-20261018`
- Approved inputs: Existing frozen persisted manifest contract and root-coordinated RED receipt when supplied
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; pre-existing shared dirty worktree preserved

## Completed

- Read source-scoped and parent Agent instructions and the root coordination inbox.
- Received root's `native-manifest-order-red-v1` receipt and explicit GO: reversed `tasks`, reversed expansion `taskRefs`, and a real checkpoint-reader reordered native manifest were accepted on the pre-fix implementation.
- Added one-pass strict persisted-order checks before typed construction for task rows, task reference arrays, expansion rows, and expansion reference arrays.
- Updated the current native-capacity addendum's Section 9 with the finding, bounded fix, and still-pending root verification state.

## Current state

- `UseTaskManifest.reopen(ObjectNode)` now rejects noncanonical native persisted order before its constructors sort it. Empty native arrays remain legal; recipe payload semantics are untouched.
- Root owns all verification. This Agent has not run compilation, tests, or a heavy command.
- Native capacity remains pending: root reports the 6GB full-graph/all-LC path reached report write without OOM, then failed an unrelated double-elapsed-versus-codec check that root is correcting before rerun. No GREEN is claimed.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/UseTaskManifest.java` — bounded persisted native-order validation.
- `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md` — Section 9 factual finding and pending-verification update.
- `progress/ontology-use-manifest-wire-order.md` — this handoff.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root `native-manifest-order-red-v1` | RED received | Three real persisted-order failures before the fix; receipt and log are root-maintained. |
| Local compile/tests | Not run | Explicitly leased to root; this Agent must not run them. |

## Decisions

- Apply strict persisted-order checks only to native reference arrays: task `entryIds`, `useRefs`, `dependencyTaskRefs`; task sequence by `taskRef`; expansions by `oldTaskRef` and expansion `taskRefs`.
- Do not sort or normalize persisted payload/recipe/text-semantic arrays, change the canonical codec, or introduce a second whole-tree copy/serialization.
- Typed constructors retain their planning-input sorting behavior; strictness is limited to persisted reopen.

## Blockers

- Awaiting root-owned test, reader/storage/CLI, and 6GB native-capacity results. The unrelated report-write elapsed-ms correction is also root-owned.

## Exact next action

- Root verifies the bounded guard and reports its receipts through the coordination inbox; preserve this handoff for that result.

## Resume checks

- Reread the root inbox before every edit, verification, and final handoff.
- Preserve all unrelated shared-worktree changes and modify only the two owned paths.

## Plan closeout destinations

- Durable decisions: Section 9 of `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`.
- Remaining issues: Root-owned verification receipts and native-capacity outcome.
- Verification and output references: Root inbox and root-run RED/GREEN receipts.
