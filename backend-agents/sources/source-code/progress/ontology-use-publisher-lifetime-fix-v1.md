# Progress: ontology-use-publisher-lifetime-fix-v1

- Status: COMPLETE
- Agent role: Terra/xhigh/Fast
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Bound the use-manifest `ObjectNode` lifetime in `OntologyCheckpointPublisher` and record the bounded hypothesis. No storage, codec, artifact, version, model-material, or public-contract changes.
- Owning plan: `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`
- Approved inputs: Root dispatch `publisher-lifetime-fix-v1`; preserved native 6 GB RED receipt `schema-trigger-diagnosis-20261019/native-transport-publish-v2-command.log`.
- Current branch/worktree: Existing dirty shared worktree; only the assigned paths will be changed.

## Completed

- Read scoped instructions, the dispatch brief, the native-capacity addendum, and the root coordination inbox.
- Confirmed the v2 `publishUses` path retains `ObjectNode nativeManifest = manifest.toJson()` in its caller frame before `modules.install`; the older `publishSingles` path is separate and outside this experiment.
- Applied the root-coordinated smaller correction: `publishUses` now passes `manifest.toJson()` directly as the unchanged `standalonePayload` final argument, without a caller-frame `ObjectNode` local.
- Updated the native-capacity addendum with the actual v2 OOM boundary and the pending-proof limitation.

## Current state

- Production edit and source review are complete; the scoped handoff is ready. Root-owned verification remains pending. No tests, builds, models, or native execution were run by this agent.

## Changed files

- `progress/ontology-use-publisher-lifetime-fix-v1.md` (this handoff only)
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointPublisher.java`
- `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run by assignment | NOT RUN | Root owns serial native 6 GB rerun, targeted P09/storage tests, and new-process Reader verification. |

## Decisions

- Root's pre-edit bytecode audit refined the smallest correction: inline `manifest.toJson()` as the unchanged use-manifest `standalonePayload` final argument, removing the caller's local slot across `modules.install`; no helper is needed.
- Treat this solely as a testable retained-tree peak hypothesis. It does not establish JVM local-variable retention or resolve all serialization/memory failures.

## Blockers

- None.

## Exact next action

- Root: run the authorized serial native 6 GB Publisher/store rerun, targeted P09/storage tests, then the new-process Reader verification; record the outcome without claiming an unrun pass.

## Resume checks

- Re-read the root coordination inbox before any edit, verification, or final handoff.
- Inspect the assigned three paths only; do not run tests, builds, models, or a native execution.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`
- Remaining issues: Root verification receipt for the native 6 GB Publisher/store rerun and new-process Reader.
- Verification and output references: Root-owned targeted P09/storage and native transport receipts.
