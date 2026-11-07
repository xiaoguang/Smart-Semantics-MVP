# Progress: Ontology refinement source identity

- Status: IN_PROGRESS
- Agent role: T01 actual-producer source-basis and legacy-admission boundary
- Model: Terra/xhigh, normal
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyRefinementInput.java`, `OntologyRuntimeCodec.java`, this handoff, and small current facts in the source-first input contract only.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T01)
- Approved inputs: Frozen T01 direct verification receipts, existing typed runtime codecs, and existing private-V2 receipt fixtures.
- Current branch/worktree: Existing shared checkout; preserve all unrelated pending work.

## Completed

- Read the source-scoped instructions, T01 plan, assigned T01 direct-red findings, related T01 handoffs, and root coordination inbox.
- Confirmed this assignment has no model call, external service, customer execution, build, test, or commit authority.
- Added the public strict runtime `SelectedSourceBasis` codec wrappers for this internal T01 handoff.
- Preserved private `legacyAdmission` exactly when supplied and otherwise retained only the explicit raw `legacyValidation.admissionState`, for ordinary and composite items.
- Accepted the two existing complete typed source-basis wire forms without converting their stored JSON, and compare imported bases by the decoded full `SelectedSourceBasis` value.

## Current state

- Implementation is ready for root-owned direct verification. No tests or builds were run in this task.

## Changed files

- `progress/ontology-refinement-source-identity.md` (this handoff).
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementInput.java` (assigned T01 identity/admission boundary).
- `src/main/java/org/sourceanalysis/app/runtime/OntologyRuntimeCodec.java` (public typed source-basis codec reuse seam).
- `docs/modules/evidence-ontology/source-first-input-contract.md` (current facts only).

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Per assignment | Root owns serial Input11/Material12/CanonicalBase2 and actual import verification. |

## Decisions

- Preserve the exact received source-basis JSON in the input wire while comparing its decoded `SelectedSourceBasis` value for canonical import identity.
- Do not derive a legacy admission default or reinterpret a private receipt's validation state.
- Reject a source-basis form unless it round-trips through its exact existing typed codec, so neither flat RuntimeCodec nor nested publication metadata may carry unrecognized or contradictory fields.

## Blockers

- None.

## Exact next action

- Root: run the leased serial `Input11`, `Material12`, `CanonicalBase2`, and actual 390 import verification; this task must not run them.

## Resume checks

- Re-read the root coordination inbox before every edit, verification, and final handoff.
- Preserve all unrelated checkout changes and do not execute tests or builds.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-input-contract.md` current-facts boundary.
- Remaining issues: Root-owned serial direct verification and actual 390 import follow-up.
- Verification and output references: `.workspace/ontology-two-layer-implementation-20261023/verification/t01-t02-t05-direct/results.json` and the root-owned targeted selectors.
