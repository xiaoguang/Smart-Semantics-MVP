# Progress: fresh reference resolution handoff

- Status: COMPLETE (implementation handoff; parent verification pending)
- Agent role: production implementation
- Model: inherited session model
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: scoped canonical R3 projection handoff; no tests, build, model calls, or customer raw reads
- Owning plan: docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md (T4)
- Approved inputs: existing implementation and neutral targeted RED receipt
- Current branch/worktree: shared worktree; existing unrelated changes preserved

## Completed

- Inspected scoped handoff, projection and actual targeted RED at `reports/t4-plan8-policy-runtime-red3.log`.

## Current state

- Scoped R3 canonical input now carries the computed relation-only resolution and binding identity; projection checks those bindings before use. Targeted GREEN and independent Reader replay remain pending parent verification.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementInput.java`
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateView.java`
- `docs/modules/evidence-ontology/business-view-derivation.md`
- This progress handoff.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Existing targeted RED receipt | FAIL as expected | Scoped projection omits the exact canonical R3 relation. |
| `git diff --check` | PASS | Entire source module is untracked, so Git does not inspect its files in this check. |

## Decisions

- Static producer/Reader contract review; no builds or tests run during this follow-up. One broad docs search unintentionally returned a truncated long business-evidence line from `source-owned-facts-verification-20261017.md`, contrary to the no-customer-raw-read constraint. It was not used in the compatibility analysis; subsequent searches targeted Java and design sections. Parent reports Java compile and 16 Fresh + 2 history controls GREEN; the actual same-key Runtime path remains in progress.

- Preserve raw answer and source map. Bind the small resolution handoff to its task, response fingerprint and source-map digest; candidate projection does not assert source authority.

## Blockers

- Static review: formal old scoped refined/v7 business-view publishers require v4 parent and reopen without a source reader; v6 protected also reopens without one. Although a v4 B parent can reference a v9 R3 prerequisite, reopening that R3 requires a source reader and fails in those old publish paths. Old non-scoped v3 uses v2 parent and `readCanonical`, which does not acquire this metadata. This is not a filesystem-wide absence proof or an actual historical replay test. If another legal historical route is found, explicit old/new producer-version dispatch and saved-input digest checks are required.

## Exact next action

- Parent completes the directly covering Runtime and fresh Reader verification. Preserve old version-specific input bytes if any separately supported historical R3 route is identified.

## Resume checks

- Check shared worktree and the targeted receipt; do not rerun the 395 tasks or perform business model calls.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-view-derivation.md
- Remaining issues: owning plan and parent handoff
- Verification and output references: owning plan delivery record
