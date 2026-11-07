# Progress: manifest-stream-fix

- Status: IN_PROGRESS
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: private `UseTaskManifest` canonical persistence streaming only
- Owning plan: `manifest-stream-fix-v1`
- Approved inputs: `UseTaskManifest.java`; the root-provided manifest read-contract RED receipt
- Current branch/worktree: preserved dirty worktree

## Completed

- Replaced constructor-wide manifest object/byte materialization with two digest-only canonical
  writer passes.
- Cached immutable graph counts and the signed canonical byte length.
- Made `canonicalJson()` write the same canonical fragments into one exact-size buffer, then make
  the sole defensive `ImmutableBytes` copy.

## Current state

The production patch is ready for root-owned serial verification. The public JSON view and strict
reopen path remain unchanged; validation has not been run by this production worker.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/UseTaskManifest.java`
- `progress/manifest-stream-fix.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| None | Not run by design | Root owns tests, consumer checks, and native verification. |

## Decisions

- Root field punctuation is written only for the fixed ASCII manifest shape. Every scalar, task,
  and expansion object is still canonicalized by the existing `CanonicalJsonCodec`.
- The exact signed byte count is checked against the Java byte-array bound before a persistence
  buffer is allocated.

## Blockers

None for the implementation handoff. Root verification remains pending.

## Exact next action

Root runs the designated manifest regressions and native graph check serially.

## Resume checks

- Read the root coordination inbox before any additional edit or verification.
- Keep the manifest-v1 bytes, identities, API, and immutable task boundaries unchanged.

## Plan closeout destinations

- Durable decisions: source and root verification receipt.
- Remaining issues: root-owned regression and native-memory results.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/manifest-stream-red-v2-receipt.json`.
