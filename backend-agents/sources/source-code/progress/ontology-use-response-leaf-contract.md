# Progress: use-first response leaf contract

- Status: COMPLETE
- Agent role: P04 closed DTO design audit and documentation
- Model: inherited design/review agent
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: source-first-response-contract.md only; production code/tests read-only
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md (P04—P07 design seams)
- Approved inputs: current response/input/prompts/README contracts; real v1 Java consumers; frozen v3/v4 experiment outputs and schemas
- Current branch/worktree: shared source-code checkout; pre-existing changes preserved

## Completed

- Read nearest instructions and existing WireContract, SchemaFactory, Response, RequestFactory, FirstRoundInputs, JobOutcome, validator/index/report.
- Identified exact four response roots and leaf-shape gaps; confirmed v1 transport/catalog/report are not use-first implementations.
- Inspected actual retained LOCAL and latest v4 R/C/B raw shapes and sent schemas through their immutable manifests; retained mechanisms and failed experiment boundaries are recorded in the current contract.
- Registered all model leaf fields/types, typed addresses, empty-reference branches, owner rules, C atomic leaves, model/program coverage separation, quantity/value-stage/metric/state fields and target-bound revision union in response §10.

## Current state

The requested documentation work is complete. Current response roots/final ten categories remain unchanged; use-first implementation, executable verification and real semantic acceptance remain pending. No product generation was invoked or planned.

## Changed files

- progress/ontology-use-response-leaf-contract.md
- docs/modules/evidence-ontology/source-first-response-contract.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short -- docs/modules/evidence-ontology/source-first-response-contract.md progress | Reviewed before edit | Current response contract and many progress files already untracked; unrelated files preserved |
| Scoped source/document reads | Complete | Old v1 root closure, whole-response completion and catalog limitations confirmed |
| Frozen v3/v4 manifest/response/schema reads | Complete | LOCAL ten classes; R stage/current ownership; C filters/ordered arguments; B roles/boundaries verified as mechanisms, not semantic success |
| git diff --check -- requested paths | No output | No tracked whitespace findings; response document was already untracked, so actual text was separately inspected |
| Scoped document text inspection | Complete | Paired code fences; no trailing whitespace; enum pipes escaped in Markdown tables; all §10 leaves reread |
| Tests/build/model/customer execution | Not run | Explicitly outside this documentation task |

## Decisions

- Keep the four existing roots and final ten categories.
- Inline evidence and generated task/category/path identities remain authoritative; do not reintroduce v1 global fact/location ledgers.
- Consumer descriptions distinguish current v1 behavior from the use-first target.
- RecordRef is task/category/actual canonical JSON Pointer; fixed dictionary properties use input keys explicitly bound to typed refs.
- GENERAL_LINK uses LEFT/RIGHT; SOURCE_SELECTION uses SOURCE/CURRENT; R Details have no free owner field.
- Value/RefSlot separate unknown content from unresolved addresses; no fake IDs for empty directories.
- C child failures remain local; only program output carries coverage basis/verified and CallPair resolution grades.
- Every actual measure owns nested valueStages/valueSummary; formula operands carry measure dependencies without another model measureRefs ledger.
- Revision branches bind exact actual prior targets and original categories/owners; all entity definitions are REPORT_ONLY.

## Blockers

No unresolved response leaf-shape blocker. Implementation/schema-provider limits and actual semantic acceptance are not claimed as verified.

Input-chain handoff risk from parent: experiment sourceScopes.literalAssignments came from an earlier sourceDistinctionScopes technical projection, not the original Step05 frontend catalog. Saved Step05 has SOURCE DIRECT_CALL ordered arguments but no separate CURRENT literal-assignment record. P03 must use existing generic lexical navigation or an approved limited mature-tool projection for candidates; never inject historical model entities or business-fixture scopes. P02 does not rerun frontend analysis or add a JS parser; unavailable literals remain Gap. This risk does not enlarge the response contract work.

## Exact next action

Parent reviews response §10 and applies its DTO/schema/validator interfaces during P04—P07; sync the input entityKey-to-EntityRef binding and preserve the CURRENT-literal input gap.

## Resume checks

- Read this progress and the current response contract; check status before edits.
- Do not execute tests, builds, models, customer code or source scans; do not modify any other file.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-first-response-contract.md
- Remaining issues: parent plan handoff
- Verification and output references: this progress; no executable verification authorized

Keep this handoff while the plan is active. Remove only during owning-plan closeout.
