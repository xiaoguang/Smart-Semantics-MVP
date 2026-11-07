# Progress: ontology-use-manifest-store-fix-v1

- Status: IN_PROGRESS
- Agent role: Terra/xhigh/Fast
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Private finite canonical validation and standalone artifact-ID calculation branch for the ontology-use task manifest only. No public contracts, codecs, policies, schemas, limits, tests, builds, model calls, or native runs.
- Owning plan: `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md` §7.1
- Approved inputs: User dispatch; root coordination inbox; preserved v2/v3 native 6 GB RED receipts.
- Current branch/worktree: Shared dirty worktree; preserve all unrelated changes. Owned production path is `src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java`.

## Completed

- Read the source-scoped instructions, design addendum §7.1, current coordination inbox, existing standalone validation, canonical codec, and the preserved working-tree delta.
- Confirmed the current general `parseCanonical` path requires whole-input and whole-canonical byte arrays and the standalone ID computation deep-copies/removes/re-encodes the document, including at staged reopen.
- Changed `validatePayload` only at its `STANDALONE_JSON` dispatch. The new `validateStandaloneJsonPayload` routes only `FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST` with `ontology-use-task-manifest-v1` to the finite private path; every other standalone payload invokes the original `parseCanonical` and `validateStandaloneJsonArtifact` sequence unchanged.
- Added the finite strict-parse, raw canonical-chunk proof, top-level `artifactId` span tracking, and incremental old-formula ID hash inside `AtomicCanonicalPublicationEngine`. The task array preserves stored order and encodes one existing-codec task element at a time; non-task root values use the existing codec unchanged.

## Current state

- Production edit is ready for root-owned compilation and invariant/native verification. No test, build, model invocation, native Publisher, new-process Reader, or CLI execution was run by this agent.

## Changed files

- `progress/ontology-use-manifest-store-fix-v1.md` (this handoff only)
- `src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check` | PASS | No whitespace errors; this is not compilation or behavioral verification. |
| Not run by assignment | NOT RUN | Root owns compilation, invariant tests, native Publisher, new-process Reader, and CLI continuation. |

## Decisions

- Use the existing codec for every non-streamed subvalue and preserve the original standalone validation as fallback whenever the parsed root is not an object or the finite discriminator does not match.
- Strict UTF-8/BOM/duplicate-key/trailing-token rejection stays at `CanonicalJsonCodec.parseStrictJson`; failed chunk canonical proof maps to the pre-existing `MODULE_PAYLOAD_NOT_CANONICAL` error. After proof, missing/mismatched declared schema/type/ID and ID digest mismatch retain `MODULE_INSTALL_REQUEST_INVALID`.
- The ID preimage updates SHA-256 with the existing domain/schema/type frames, the unsigned JSON length, then raw prefix/suffix around the exact tracked root field. It adds no semantic task sorting, whole-graph canonical output, deep copy, SHA-only canonical shortcut, or new unknown-root-field gate.

## Blockers

- None.

## Exact next action

- Root: compile and run Luna's invariant tests, then serially run the same 6 GB native Publisher, new-process Reader, and CLI continuation. Verify the exact type/schema branch against the old codec/ID oracle and rejection cases before any success claim.

## Resume checks

- Re-read the root coordination inbox before every edit, verification, and final handoff.
- Preserve unrelated shared-worktree changes; do not alter codecs, public contracts, schemas, policies, limits, tests, or root-owned documentation.

## Plan closeout destinations

- Durable decisions: Root-owned addendum §7.1.
- Remaining issues: Root-owned compile/invariant and native 6 GB publication/reopen verification.
- Verification and output references: Root coordination inbox and root-owned receipts.
