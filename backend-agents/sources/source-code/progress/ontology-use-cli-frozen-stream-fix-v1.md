# Progress: ontology-use-cli-frozen-stream-fix-v1

- Status: COMPLETE
- Agent role: Production Terra/xhigh
- Model: Production Terra/xhigh assignment
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Private V8 frozen-configuration canonical transport adaptation in `OntologyConfiguredRuntime`, plus this handoff only.
- Owning plan: `cli-frozen-stream-fix-v1` / approved P00-P13 evidence-ontology plan.
- Approved inputs: Frozen V8 design §7.2; root coordination inbox; current assigned runtime source.
- Current branch/worktree: Shared source-code worktree; preserve unrelated dirty files.

## Completed

- Read the source-scoped instructions, the V8 addendum §7.2, the current runtime paths, and the root coordination inbox.
- Confirmed the root guidance: helpers are canonical transport only; existing V8 semantic validation remains unchanged.
- Added the finite V8 root → `useExecution` → `useManifest` → `tasks` writer. It counts exact bytes before one exact allocation, delegates ordinary values and complete tasks to `CanonicalJsonCodec`, and emits codec-sized chunks through `OutputStream` sinks.
- Wired V8-only write, streamed reference digest, exact canonical equality matcher, and strict reopen transport proof. V6 and unrelated canonical comparisons remain on the prior codec path.

## Current state

- Production implementation is complete and ready for root-owned verification.
- `validateFrozenV8` and `UseTaskManifest.reopen` remain after the V8 transport proof; the private helpers do not add semantic field obligations.

## Changed files

- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java`.
- `progress/ontology-use-cli-frozen-stream-fix-v1.md` (this required handoff).

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check -- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java progress/ontology-use-cli-frozen-stream-fix-v1.md` | Passed | No whitespace errors. |
| Not run | Deferred by assigned author restrictions | Root owns tests, builds, CLI checks, and native capacity verification. |

## Decisions

- Segment only V8 root → `useExecution` → `useManifest` → `tasks`; ordinary nodes and each complete task retain existing codec encoding.
- Preserve strict raw-byte canonical proof on V8 reopen and existing `validateFrozenV8` semantics.
- Reuse the V8 bytes made by `writeFrozen` for digest/reference, persistent write, and collision comparison; direct V8 `referenceFor` uses the segmented digest sink; V8 equality uses a full byte matcher rather than digest equality.

## Blockers

- None.

## Exact next action

- Root runs the independent old-codec invariants, CLI16, and serial native 6 GB start/new-process drift checks.

## Resume checks

- Re-read the root coordination inbox before any edit, verification, or final handoff.
- Do not run tests, builds, models, customer execution, or heavy commands as this author.

## Plan closeout destinations

- Durable decisions: Root-owned V8 addendum and implementation delivery record.
- Remaining issues: Root-owned verification, including old-codec invariants, CLI16, and 6 GB native checks.
- Verification and output references: Root coordination task directory and its receipts.
