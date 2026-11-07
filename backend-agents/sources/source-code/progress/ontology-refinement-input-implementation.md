# Progress: Ontology refinement input implementation

- Status: IN_PROGRESS
- Agent role: T01 production implementation
- Model: Terra/xhigh, normal
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: New `OntologyRefinementInput` immutable handoff and only the required record-directory visibility adjustment.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T01)
- Approved inputs: Existing formal `OntologyUseCheckpoint`/published outcomes; frozen private-V2 import receipts; synthetic verified test projections.
- Current branch/worktree: Existing `codex/technical-analysis-cli-vue-deps` checkout; preserve unrelated pending work.

## Completed

- Read the source-scoped instructions, current two-layer plan/design, T01 RED receipt, T01 fixtures, and root coordination inbox.
- Confirmed the assignment does not invoke a model, external service, customer execution, build, or test.
- Added the immutable v1 input handoff with formal typed canonical construction, finite private-V2 receipt import, defensive JSON output, and strict reopen validation.
- Kept synthetic test wire adapters package-private and used the existing complete record directory for the typed canonical path.
- Completed the v2 finite-batch import boundary: ordinary and composite item metadata now retain actual validation/legacy identities; a composite may use its actual normalized-response SHA or declared selected-candidate SHA, and v2 alone permits a truthful null combined citation/reference map.
- Derived private record keys only from supplied descriptor records. Missing payload pointers become local `RECORD_PATH_NOT_FOUND` diagnostics. The refinement input accepts private `associations` keys with the existing canonical JSON-Pointer rule without widening the old L/R/C/B category wire.

## Current state

- The production source changes are ready for the root-owned serial compile and direct T01 test lease. The actual 390-candidate typed import and any formal storage integration remain root/later-work responsibilities; no constructor or import command was run here.

## Changed files

- `progress/ontology-refinement-input-implementation.md` (this handoff).
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementInput.java` (new immutable handoff).
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRecordRef.java` (visibility-only public canonical JSON-Pointer predicate for the refinement-owned association key check).
- `docs/modules/evidence-ontology/source-first-input-contract.md` (actual T01/T02 boundary).
- `docs/modules/evidence-ontology/source-first-response-contract.md` (actual T02 location result fields).
- `progress/ontology-refinement-material-implementation.md` is the paired T02 handoff.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Per assignment | Root owns serial compilation and test verification. |
| `git diff --check` | Passed | No whitespace errors in the working patch. |

## Decisions

- Retain canonical source identity through `OntologyPublicationSupport.metadataNode`; input origin is a separate source role.
- Preserve private-V2 paths/hashes as declared receipt metadata only; this seam never claims bytes were opened merely because a path exists.
- A same-task canonical/private collision retains both records and creates an unselected source-candidate row; no source is chosen implicitly.
- `associations` is accepted only on this private refinement key path. It remains a finite descriptor-derived category, not a change to `OntologyRecordRef.CATEGORIES` or the historical wire.

## Blockers

- None.

## Exact next action

- Root: run the current serial compilation and the direct `OntologyRefinementInputTest` selector; then perform the separately owned actual 390 typed-import and storage checks.

## Resume checks

- Re-read the root coordination inbox before every edit, verification, and final handoff.
- Preserve all unrelated checkout changes and do not execute tests or builds.

## Plan closeout destinations

- Durable decisions: T01 handoff contract in the owning two-layer design/response contract if documentation update is needed.
- Remaining issues: Root must verify the actual 390 typed import; persistence/reopen consumers remain later T01/T07 work.
- Verification and output references: T01 RED receipt at `.workspace/ontology-two-layer-implementation-20261023/verification/t01-red-results.json`; root-owned selector `org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInputTest`.
