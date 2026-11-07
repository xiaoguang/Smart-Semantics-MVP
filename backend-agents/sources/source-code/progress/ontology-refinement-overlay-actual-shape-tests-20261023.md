# Progress: T04 actual business-view and ADD_RECORD overlay regressions

- Status: COMPLETE
- Agent role: direct T04 regression tests only
- Model: Codex delegated test agent
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyRefinementOverlayTest.java` and its small synthetic baseline fixture; no production edits
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T04)
- Approved inputs: existing eight overlay tests, current overlay implementation, and read-only top-level shape inspection of the local run-4 business-view output
- Current branch/worktree: shared worktree; unrelated changes preserved

## Completed

- Added one SAME regression using the historical business-view field shapes: `owners[]` on measures, metrics, and actions; `appliesTo[]` on rules; `targets[]` on effects; and nested `objects[].properties[]` with inherited object ownership.
- Asserted that only those registered typed fields are rewritten to `obj-alpha`, while array order, source facets, free text, synthetic original snapshots, arbitrary references, nested property keys, and the independent sibling link remain unchanged.
- Added one MOVE_OWNER regression using explicit `ownerField`, exact `ownerBefore`/`ownerAfter` arrays, and multiple owners for measures, metrics, actions, and rules. The metric operands must retain their original order.
- Added one dependency-ordered `ADD_RECORD` regression for a synthetic object, property, and measure. It preserves complete `sourceFacets` and rejects an attempted overwrite of an existing object key.
- Added one invalid-ADD regression covering an unknown basis despite a decision-owned fake receipt, a duplicate key, a measure with a missing owner, a mismatched `after.key`, and an unsupported target category. Each bad decision is isolated while an independent valid object is retained.
- Extended only `overlay-baseline.json` with compact `SYNTHETIC` records and basis refs; no business data was copied from the 56 MB historical output.
- Added a `verifiedSourceReceipts` registry fixture with the required raw-quote, location, digest, continuous-match, and source-basis fields. Decisions cannot extend this registry with their own source claims.
- Corrected the ADD regression's missing-category assertion to use a boolean AssertJ assertion after root's focused compile identified the invalid `JsonNode` assertion method.

## Current state

The direct tests are written against the existing package-private `applyWire` seam. They intentionally expose the current API gaps: registered plural owner/target fields and nested inherited properties are not currently rewritten; `MOVE_OWNER` only accepts singular `ownerRef` strings; and there is no finite, evidence-gated `ADD_RECORD` path.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlayTest.java`
- `src/test/resources/refinement-v1/overlay-baseline.json`
- This progress note

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Completed before edits | Existing unrelated worktree changes preserved |
| Read-only `jq empty` on `overlay-baseline.json` | Passed | Synthetic fixture is valid JSON; objects=3, measures=3, metrics=2, actions=1, rules=1, effects=1, verifiedSourceReceipts=4 |
| Tests/build/model execution | Intentionally not run here | Root owns the serial recompile and direct verification after this assertion fix |

## Decisions

- All added values are explicitly marked `SYNTHETIC`; they are shape fixtures rather than business claims.
- The SAME contract treats nested object properties as inherited by the representative object and preserves their keys/content; it does not recursively replace arbitrary strings.
- `MOVE_OWNER` must accept an explicit owner field and complete ordered arrays. The resulting array is the supplied `ownerAfter`, so existing owners survive when included there. Singular `ownerRef` remains covered by the prior test.
- `ADD_RECORD` requires `before: null`, a finite approved catalog category, a matching `targetKey` and `after.key`, registered evidence basis refs, and dependency order. It must append a new key without overwriting existing records; mismatched keys and unsupported categories are rejected.
- Source receipts are trusted baseline registrations. A decision-supplied receipt-like object cannot make an unknown basis valid; the kernel validates the registry shape and basis identity but does not read files or infer model semantics.

## API changes needed

- Register and rewrite `owners[]` for measures, metrics, and actions, `appliesTo[]` for rules, and `targets[]` for effects when an object alias is accepted; preserve each array's order.
- Preserve and combine nested `objects[].properties[]` under the representative object because property ownership is inherited from that object. Do not rewrite nested property keys, free text, snapshots, or other unregistered fields.
- Extend `MOVE_OWNER` parsing/application with `ownerField`, array-valued `ownerBefore`, and array-valued `ownerAfter`; validate the exact preimage and registered object owners before replacing that field. Keep the singular `ownerRef` path.
- Keep source facets, original snapshots, basis references, independent siblings, and ordered metric operands unchanged through both operations.
- Add a closed `ADD_RECORD` decision path for approved catalog categories only. Validate `before:null`, `after.key == targetKey`, non-duplicate keys, trusted `verifiedSourceReceipts`, and real typed dependencies (`ownerRef`, plural owners, and the relevant registered arrays) in decision order.
- Keep source receipts outside decision payload authority: only the baseline/material-verified registry can authorize a basis. Reject unknown basis, duplicate keys, invalid dependency refs, and unsupported target kinds without dropping unrelated accepted additions.

## Blockers

- None for the scoped test work. Execution remains intentionally deferred to the root coordinator.

## Exact next action

- Root coordinator should implement the API changes above, then run only the direct overlay test class and report the result.

## Resume checks

- Re-read this note and the two changed test/fixture files before any follow-up. Do not run a broader suite or modify production from this scoped follow-up.

## Plan closeout destinations

- Durable decisions: T04 overlay contract and the API changes listed above.
- Remaining issues: parent production implementation and direct verification.
- Verification and output references: this note and the direct test class.
