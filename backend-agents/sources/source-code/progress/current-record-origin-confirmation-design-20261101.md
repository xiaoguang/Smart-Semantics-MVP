# Progress: current-record origin confirmation and detailed design

- Status: COMPLETE_DESIGN_ONLY (owning implementation plan remains open)
- Agent role: source verification and design only
- Started: 2026-11-01
- Scope: confirm one saved current relation's original BUILD/PATCH material; supplement the existing production design after confirmation
- Owning plan: docs/plans/evidence-ontology-current-thin-production-implementation.md, remaining correction handoff and bounded business-effect checks
- Approved inputs: existing v24 result, v11 origin metadata, exact selected BUILD/PATCH journal and policy
- Worktree: pre-existing dirty changes preserved

## Completed

Read actual draft, protected policy and correction-loop consumers. A real payment writeback relation traces to an isolated generated BUILD record, exact original receipt, original start/outcome/raw, stable identity and two saved PATCH entries. Primary agent independently checked original and round-two journal hashes and exact original record preimage. Source proof, complete history, budget and current preimage are not inferred from those matches.

## Current state

Two independent ultra read-only reviews found substantive gaps in the prior design: v4 binds the old BUILD preimage and cannot incrementally edit the materialized current record; historical audit must not enter the next-round gate; selected origin alone does not prevent full-source loading; projection identity is not content equivalence. The owning section is replaced with the complete current-correction design. Original BUILD plus real round2 reproduces the v11 native result; actual endpoint decisions and projection reproduce the selected v24 content without unexplained differences. This is read-only evidence, not a formal production-gate pass.

## Changed files

This progress file; business-view-derivation.md, current thin implementation plan, module README and existing backlog; private material-check/design-validation receipts; live retained-index owner hashes. Historical 207 payloads preserved. No business after-image, original answer, prompt, schema or production source changed.

## Verification

- Read-only source hashes still match the previously tested final implementation.
- Original BUILD started/outcome/decoded raw and exact link preimage hashes match the saved originalBuildReceipt.
- Saved round-two PATCH input/raw hashes match the current origin metadata.
- No formal source/budget gate replay or new correctness claim.
- Last verified production/test source guard remains unchanged across all 28 tracked delta files; targeted documentation references checked. No test/Java application/full suite/395 dispatch was run for this documentation work.

## Decisions

- Distinguish current relation, generated link and original LOCAL investigation target.
- A material trace does not authorize a third/fourth call or imply a new business error.
- Strictly retain v4/v3 for historical authentication. The proposed successor separates the immutable origin/ledger from retained native, forward-reconstructed current edit, and public preimages; no history-wide reconstruction or new framework.
- Historical authentication is only the first acceptance slice. The full design also specifies current PATCH, typed replacement, decision dependency carry-forward, formal publication and fresh reading. A new saved-candidate adoption branch must not re-enter next-round preparation.

## Blockers

Directly passing the current v24 projected record to v4 is incompatible. This is corrected in design, not in production. The current-edit successor and bounded source/closure/history/formal consumers remain unimplemented. Existing real history has no new next-round recipe and cannot authorize another start. Effects, display grouping and first-layer input noise remain separate open tasks.

## Exact next action

Implementation is unstarted. On authorized continuation, first build the bounded historical/current-content positive and negative checks using retained real artifacts; then prove the new current contract separately with scripted Provider, exact saved-candidate acceptance, formal publication and fresh Reader. Do not infer new round authorization or recreate a business answer. Keep this handoff while the owning implementation plan remains open.

## Plan closeout destinations

- Durable decisions: business-view-derivation.md
- Remaining issues: current implementation plan and existing backlog
- Verification references: private current-record-origin material receipt
- Retain this handoff while the owning implementation plan remains open; retain original artifacts and the pre-review document bytes.
