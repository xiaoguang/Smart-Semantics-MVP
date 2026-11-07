# Progress: Private canonical definition adoption tool

- Status: COMPLETE
- Agent role: private experiment adoption implementer
- Model: inherited parent model
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: `run-1/CanonicalAdopt.java`, `CanonicalAdoptTest.java`, `adoption-tool.md`, relevant experiment documentation/current facts, this progress file.
- Owning plan: experiment design E5 and findings EXP-06/EXP-09.
- Approved inputs: explicit selection manifest; immutable base request/provenance; explicitly selected original response rounds and their actual requests.
- Current branch/worktree: shared existing worktree; no production or other agents' code edits.

## Completed

- Parent explicitly authorized a private thin selector after observed whole-response correction regressions.
- Agreed manifest/API and output contract with parent; no model calls.

## Current state

Implementation and direct RED/GREEN complete. Parent executed four real explicit selections:55 derived definitions,337 distinct original entity members; no reference isolation. This is program-level adoption, not full semantic success. Parent's separate pilot model calls are not invoked by this tool/subtask.

## Changed files

- This progress file.
- `run-1/CanonicalAdopt.java`, `CanonicalAdoptTest.java`, `adoption-tool.md`, `adoption-tool-green.txt`, local `adopt-test-classes/`.
- Exporter's own nested-key/origin follow-up and tests; current design/backlog reflect these engineering changes.

## Verification

Only the new direct main tests ran; no full suite or customer build.

| Check | Result |
| --- | --- |
| Missing adopt(Path,Path) direct behavior test | observed RED before implementation |
| Java17 javac -Xlint:deprecation, only adopter/test | exit0, no warnings |
| Final CanonicalAdoptTest | exit0, exact copies/nested child/pending/origins/duplicate keys/source drift/immutability |
| Parent's four real selection artifacts, read-only recount |55 definitions,337 distinct original entity members; origin receipts exist |
| Export nested-key/origin test | observed RED then GREEN, only exporter direct test |
| Design/backlog local link/fence checks | passed |

## Decisions

- `CanonicalAdopt <selection.json> <new-output-dir>` writes derived response/checks/origin/adoption; existing directory rejected.
- Descriptor explicitly labels derived composition; raw model responses remain linked and untouched.
- Actual per-round source key/text mappings must match the initial base. Selected definitions and owners close against same-task selections or actual accepted global IDs.
- Preserve validated original pending items conservatively and add pending for all uncovered base members.
- Definition selection does not automatically adopt response distinctions; preserve originals through origin links and record this policy explicitly.

## Blockers

None.

## Exact next action

Parent performs semantic pilot review/adoption. This agent separately reads five actual pilot responses at parent's request, without code changes or model calls.

## Resume checks

Read progress, inspect Git status, and check direct RED/GREEN receipts before continuing.

## Plan closeout destinations

- Durable decisions: `run-1/adoption-tool.md`, experiment design/backlog.
- Remaining issues: semantic adoption and real experiment checks remain parent-owned.
- Verification/output references: direct test receipts in `run-1/`.

Keep this handoff while parent plan is active.
